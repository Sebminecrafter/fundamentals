package io.github.sebminecrafter.fundamentals.IO;

import io.github.sebminecrafter.fundamentals.Main;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Level;

/**
 * The plugin config. Chat and server list ping handlers read it from other threads while the main thread can
 * change it (reloading, enabling and disabling commands), so everything that touches the YAML is synchronized.
 */
public class Config {
    private YamlConfiguration config;
    private final File file;
    private final Logging logger;
    private final JavaPlugin plugin;

    /**
     * Creates a new config instance and loads it.
     * @param plugin The main plugin instance
     */
    public Config(JavaPlugin plugin) {
        this.logger = Main.logger;
        this.file = new File(plugin.getDataFolder() + File.separator + "config.yml");
        this.plugin = plugin;
        loadConfig();
    }

    /// Loads the config into the current state from the file
    public void loadConfig() {
        // Read the file outside the lock, so other threads aren't blocked by it
        YamlConfiguration loaded = YamlLoader.load(plugin, logger, "config.yml");
        synchronized (this) {
            this.config = loaded;
        }
    }

    /**
     * Checks if a feature is enabled. This is the same as running
     * {@code getBoolean("enabled.[...]")} except that it will always
     * return {@code true} for "cmds.fundamentals".
     * @param path the path (without "enabled." in front of it)
     * @return whether {@code enabled.[path]} is true
     */
    public boolean isEnabled(String path) {
        if (Objects.equals(path, "cmds.fundamentals")) return true;
        return getBoolean("enabled."+path);
    }


    public synchronized void setEnabled(String path, boolean value) {
        config.set("enabled."+path, value);
        saveConfig();
    }

    /// Saves the current state of the config
    public synchronized void saveConfig() {
        try {
            config.save(file);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Error saving config!");
            logger.log(Level.SEVERE, e.getMessage());
        }
    }

    /**
     * Gets a string from the config
     * @param path the path of the string in the config
     * @return the string, or null if it doesn't exist
     */
    public synchronized String getString(String path) {
        return config.getString(path);
    }

    /**
     * Gets an integer from the config
     * @param path the path in the config
     * @return the value of the int, or 0 if it doesn't exist
     */
    public synchronized int getInt(String path) {
        return config.getInt(path);
    }

    /**
     * Gets a boolean value from the config
     * @param path The path of the boolean
     * @return The value of boolean, or {@code false} if it doesn't exist
     */
    public synchronized boolean getBoolean(String path) {
        return config.getBoolean(path);
    }

    /**
     * Gets a {@link ConfigurationSection} from the config
     * @param path the path of the configuration section to get
     * @return the {@link ConfigurationSection} if one was found
     */
    public synchronized ConfigurationSection getConfigurationSection(String path) {
        return config.getConfigurationSection(path);
    }

    /**
     * Gets a string list from the config
     * @param path The path of the list
     * @return The strings at {@code path}
     */
    public synchronized List<String> getStringList(String path) {
        return config.getStringList(path);
    }

    /**
     * Gets a string map from the config
     * @param path The path of the map
     * @return The strings at {@code path}, by key in file order, or empty if none were found.
     */
    public synchronized Map<String, String> getStringMap(String path) {
        Map<String, String> values = new LinkedHashMap<>();
        ConfigurationSection section = config.getConfigurationSection(path);
        if (section == null) return values;
        for (String key : section.getKeys(false)) {
            String value = section.getString(key);
            if (value != null) values.put(key, value);
        }
        return values;
    }
}
