package io.github.sebminecrafter.fundamentals.IO;

import io.github.sebminecrafter.fundamentals.Main;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.List;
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

    public Config(JavaPlugin plugin) {
        this.logger = Main.logger;
        this.file = new File(plugin.getDataFolder() + File.separator + "config.yml");
        this.plugin = plugin;
        loadConfig();
    }

    public void loadConfig() {
        // Read the file outside the lock, so other threads aren't blocked by it
        YamlConfiguration loaded = YamlLoader.load(plugin, logger, "config.yml");
        synchronized (this) {
            this.config = loaded;
        }
    }

    public boolean isEnabled(String path) {
        if (Objects.equals(path, "cmds.fundamentals")) return true;
        return getBoolean("enabled."+path);
    }

    public synchronized void setEnabled(String path, boolean value) {
        config.set("enabled."+path, value);
        saveConfig();
    }

    public synchronized void saveConfig() {
        try {
            config.save(file);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Error saving config!");
            logger.log(Level.SEVERE, e.getMessage());
        }
    }

    public synchronized String getString(String path) {
        return config.getString(path);
    }
    public synchronized int getInt(String path) {
        return config.getInt(path);
    }
    public synchronized boolean getBoolean(String path) {
        return config.getBoolean(path);
    }
    public synchronized ConfigurationSection getConfigurationSection(String s) {
        return config.getConfigurationSection(s);
    }
    public synchronized List<String> getStringList(String path) {
        return config.getStringList(path);
    }
}
