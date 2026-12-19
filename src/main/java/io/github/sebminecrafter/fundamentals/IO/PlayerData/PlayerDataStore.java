package io.github.sebminecrafter.fundamentals.IO.PlayerData;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/// Persists each player's data as a JSON file in the plugin's
/// playerdata directory.
public class PlayerDataStore implements Listener {
    /// Logger used for player-data persistence errors.
    private static final Logger LOGGER = Logger.getLogger(PlayerDataStore.class.getName());

    /// Directory containing player-data files.
    private final Path folder;
    /// In-memory data for currently loaded players.
    private final Map<UUID, PlayerData> cache = new ConcurrentHashMap<>();
    /// JSON serializer used to read and write player data.
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    /// Creates the player-data directory and registers join/quit listeners.
    ///
    /// @param plugin the plugin instance
    /// @throws IOException if the player-data directory cannot be created
    public PlayerDataStore(JavaPlugin plugin) throws IOException {
        this.folder = plugin.getDataFolder().toPath().resolve("playerdata");
        Files.createDirectories(folder);
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    /// Gets player data, loading it from disk when it is not cached.
    ///
    /// @param player the UUID of the player
    /// @return the player's data
    public PlayerData get(UUID player) {
        if (Bukkit.getPlayer(player) == null)
            return load(player); // if the player isn't online, don't cache
        return cache.computeIfAbsent(player, this::load);
    }

    /// Saves cached data for a player to disk.
    ///
    /// @param player the UUID of the player to save
    /// @return {@code true} if saving succeeded or there was no cached data
    public boolean save(UUID player) {
        PlayerData data = cache.get(player);
        if (data == null)
            return true;
        Path file = fileFor(player);
        Path temp = folder.resolve(player + ".json.tmp");
        try {
            // use data lock and temp file for safety
            String json = data.locked(() -> gson.toJson(data));
            try (Writer writer = Files.newBufferedWriter(temp)) {
                writer.write(json);
            }
            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Could not save " + file.getFileName(), e);
            return false;
        }
    }

    /// Removes player data from the in-memory cache.
    ///
    /// @param player the UUID of the player to unload
    public void unload(UUID player) {
        cache.remove(player);
    }

    /// Saves every currently cached player's data.
    public void saveAll() {
        cache.keySet().forEach(this::save);
    }

    /// Loads a player's data from disk, recovering from malformed JSON.
    ///
    /// @param player the UUID of the player to load
    /// @return the loaded data, or default data if the file is missing or malformed
    private PlayerData load(UUID player) {
        Path file = fileFor(player);
        if (Files.notExists(file))
            return new PlayerData();

        try (Reader reader = Files.newBufferedReader(file)) {
            PlayerData data = gson.fromJson(reader, PlayerData.class);
            return data != null ? data : new PlayerData();
        } catch (JsonParseException e) {
            Path backup = folder.resolve(player + ".json.corrupt");
            LOGGER.warning("Could not parse " + file.getFileName() + " (" + e.getMessage()
                    + "); moving it to " + backup.getFileName());
            try {
                Files.move(file, backup, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException moveError) {
                LOGGER.log(Level.SEVERE, "Could not move corrupt file aside", moveError);
            }
            return new PlayerData();
        } catch (IOException e) {
            // Don't hand back empty data here: a later save would overwrite a good file
            // that we merely failed to read. Fail loudly instead.
            throw new RuntimeException("Could not read " + file.getFileName(), e);
        }
    }

    /// Resolves the JSON file for a player.
    ///
    /// @param player the player's UUID
    /// @return the path to the player's data file
    private Path fileFor(UUID player) {
        return folder.resolve(player + ".json");
    }

    /// Loads and refreshes player data when a player joins.
    ///
    /// @param event the join event
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        PlayerData data = get(player.getUniqueId());
        data.update(player);
    }

    /// Saves and unloads player data when a player quits.
    ///
    /// @param event the quit event
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        save(id);
        cache.remove(id);
    }
}
