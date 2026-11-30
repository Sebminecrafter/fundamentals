
package io.github.sebminecrafter.fundamentals.IO;

import com.google.gson.*;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class OfflinePlayerCache implements Listener, AutoCloseable {

    private final File userCacheFile;
    private final JavaPlugin plugin;

    private volatile Map<String, UUID> cache = Map.of();
    private final Object lock = new Object();

    private BukkitTask syncTask;

    public OfflinePlayerCache(JavaPlugin plugin) {
        this.plugin = plugin;
        this.userCacheFile = new File(Bukkit.getWorldContainer(), "usercache.json");

        Bukkit.getPluginManager().registerEvents(this, plugin);

        sync();

        // Synchronize every 5 minutes.
        syncTask = Bukkit.getScheduler().runTaskTimerAsynchronously(
                plugin, this::sync, 6000L, 6000L
        );
    }

    /**
     * Reloads the player cache from usercache.json.
     */
    public void sync() {
        Map<String, UUID> updated = new HashMap<>();

        if (userCacheFile.exists()) {
            try (Reader reader = Files.newBufferedReader(userCacheFile.toPath())) {
                JsonArray profiles = JsonParser.parseReader(reader).getAsJsonArray();

                for (JsonElement element : profiles) {
                    JsonObject profile = element.getAsJsonObject();

                    String name = profile.get("name").getAsString();
                    UUID uuid = UUID.fromString(profile.get("uuid").getAsString());

                    updated.put(normalize(name), uuid);
                }
            } catch (IOException | JsonParseException | IllegalStateException | IllegalArgumentException e) {
                plugin.getLogger().warning("Failed to synchronize usercache.json: " + e.getMessage());
                return;
            }
        }

        // Preserve players currently online in case the file hasn't been updated yet.
        synchronized (lock) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                updated.put(normalize(player.getName()), player.getUniqueId());
            }

            cache = Map.copyOf(updated);
        }
    }

    /**
     * Updates the cache when a player joins.
     */
    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        synchronized (lock) {
            Map<String, UUID> updated = new HashMap<>(cache);
            updated.put(normalize(player.getName()), player.getUniqueId());
            cache = Map.copyOf(updated);
        }
    }

    /**
     * Gets an offline player, if their profile exists.
     *
     * @return an {@link Optional} of an {@link OfflinePlayer} or an empty {@link Optional}
     */
    public Optional<OfflinePlayer> getOfflinePlayer(String name) {
        if (name == null || name.isBlank()) return Optional.empty();

        Player online = Bukkit.getPlayerExact(name);
        if (online != null) return Optional.of(online);

        UUID uuid = cache.get(normalize(name));

        return uuid == null
                ? Optional.empty()
                : Optional.of(Bukkit.getOfflinePlayer(uuid));
    }

    private static String normalize(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    /**
     * Stops automatic synchronization.
     */
    @Override
    public void close() {
        if (syncTask != null) {
            syncTask.cancel();
            syncTask = null;
        }
    }
}
