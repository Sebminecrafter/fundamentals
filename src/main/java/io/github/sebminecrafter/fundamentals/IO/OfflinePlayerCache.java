package io.github.sebminecrafter.fundamentals.IO;

import com.google.gson.*;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.IllegalPluginAccessException;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/// Uses the Bukkit usercache.json to keep track of offline players
public class OfflinePlayerCache implements Listener, AutoCloseable {
    /// Names remembered as "not found" until the next sync, so repeated typos don't
    /// search the player data again.
    private static final int MAX_MISSES = 256;
    /// The user cache file (Bukkit usercache.json)
    private final File userCacheFile;
    /// The main plugin instance
    private final JavaPlugin plugin;
    /// Cache map keeps track of recently queried offline players
    private volatile Map<String, UUID> cache = Map.of();
    /// Lock on usercache.json
    private final Object lock = new Object();
    /// Only used on the main thread
    private final Set<String> misses = new HashSet<>();
    /// {@link BukkitTask} for syncing usercache.json
    private BukkitTask syncTask;

    /// Creates a new instance of OfflinePlayerCache and registers listeners
    ///
    /// @param plugin The main plugin instance
    ///
    public OfflinePlayerCache(JavaPlugin plugin) {
        this.plugin = plugin;
        this.userCacheFile = new File(Bukkit.getWorldContainer(), "usercache.json");

        Bukkit.getPluginManager().registerEvents(this, plugin);

        sync();

        // Synchronize every 5 minutes.
        syncTask = Bukkit.getScheduler().runTaskTimerAsynchronously(
                plugin, this::syncAsync, 6000L, 6000L);
    }

    /// Reloads the player cache from usercache.json. Must be called from the
    /// main thread.
    public void sync() {
        merge(readUserCache());
    }

    /// Reads the file off the main thread, then hands the result over to it.
    private void syncAsync() {
        Map<String, UUID> fromFile = readUserCache();
        if (fromFile == null)
            return;

        try {
            Bukkit.getScheduler().runTask(plugin, () -> merge(fromFile));
        } catch (IllegalPluginAccessException e) {
            // The plugin is being disabled
        }
    }

    /// Reads usercache.json. A malformed profile is skipped, the rest are still
    /// used.
    ///
    /// @return the profiles, or `null` if the file couldn't be read
    ///
    private Map<String, UUID> readUserCache() {
        Map<String, UUID> profiles = new HashMap<>();
        if (!userCacheFile.exists())
            return profiles;

        try (Reader reader = Files.newBufferedReader(userCacheFile.toPath())) {
            JsonArray array = JsonParser.parseReader(reader).getAsJsonArray();

            for (JsonElement element : array) {
                try {
                    JsonObject profile = element.getAsJsonObject();
                    String name = profile.get("name").getAsString();
                    UUID uuid = UUID.fromString(profile.get("uuid").getAsString());

                    profiles.put(normalize(name), uuid);
                } catch (RuntimeException e) {
                    // Skip this profile
                }
            }
            return profiles;
        } catch (IOException | JsonParseException | IllegalStateException e) {
            plugin.getLogger().warning("Failed to synchronize usercache.json: " + e.getMessage());
            return null;
        }
    }

    /// Replaces the cache with `fromFile`. Must be called from the main thread.
    ///
    /// @param fromFile the profiles read from the user cache file
    private void merge(Map<String, UUID> fromFile) {
        if (fromFile == null)
            return;

        Map<String, UUID> updated = new HashMap<>(fromFile);

        // Preserve players currently online in case the file hasn't been updated yet.
        for (Player player : Bukkit.getOnlinePlayers()) {
            updated.put(normalize(player.getName()), player.getUniqueId());
        }

        synchronized (lock) {
            cache = Map.copyOf(updated);
        }
        misses.clear();
    }

    /// Adds a username-to-UUID association to the cache.
    ///
    /// @param name the player's username
    /// @param uuid the player's UUID
    private void remember(String name, UUID uuid) {
        synchronized (lock) {
            Map<String, UUID> updated = new HashMap<>(cache);
            updated.put(normalize(name), uuid);
            cache = Map.copyOf(updated);
        }
    }

    /// Updates the cache when a player joins.
    ///
    /// @param event The {@link PlayerJoinEvent}
    ///
    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        remember(player.getName(), player.getUniqueId());
    }

    /// Gets an offline player, if their profile exists. Must be called from the
    /// main thread.
    ///
    /// @param name The username to query
    /// @return an {@link Optional} of an {@link OfflinePlayer} or an empty
    ///         {@link Optional}
    ///
    public Optional<OfflinePlayer> getOfflinePlayer(String name) {
        if (name == null || name.isBlank())
            return Optional.empty();

        Player online = Bukkit.getPlayerExact(name);
        if (online != null)
            return Optional.of(online);

        String key = normalize(name);
        UUID uuid = cache.get(key);
        if (uuid != null)
            return Optional.of(Bukkit.getOfflinePlayer(uuid));

        // usercache.json only has recent players, so look through everyone's player
        // data
        // (once per name until the next sync)
        if (misses.contains(key))
            return Optional.empty();

        for (OfflinePlayer candidate : Bukkit.getOfflinePlayers()) {
            String candidateName = candidate.getName();
            if (candidateName != null && candidateName.equalsIgnoreCase(name)) {
                remember(candidateName, candidate.getUniqueId());
                return Optional.of(candidate);
            }
        }

        if (misses.size() >= MAX_MISSES)
            misses.clear();
        misses.add(key);
        return Optional.empty();
    }

    /// Normalizes a username for case-insensitive lookup.
    ///
    /// @param name the username to normalize
    /// @return the lowercase username
    private static String normalize(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    /// Stops automatic synchronization.
    @Override
    public void close() {
        if (syncTask != null) {
            syncTask.cancel();
            syncTask = null;
        }
    }
}
