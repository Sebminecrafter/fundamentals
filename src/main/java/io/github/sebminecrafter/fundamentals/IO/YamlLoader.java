package io.github.sebminecrafter.fundamentals.IO;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.logging.Level;

public final class YamlLoader {
    private static final int CONFIG_VERSION = 1;

    public YamlLoader() {
        throw new UnsupportedOperationException("Cannot instantiate utility class");
    }

    public static YamlConfiguration load(JavaPlugin plugin, Logging logger, String resourceName) {
        File file = new File(plugin.getDataFolder() + File.separator + resourceName);

        if (!file.exists()) {
            plugin.saveResource(resourceName, false);
        }

        YamlConfiguration defaults = loadDefaults(plugin, logger, resourceName);
        YamlConfiguration configuration = new YamlConfiguration();
        if (defaults != null) configuration.setDefaults(defaults);

        try {
            configuration.options().parseComments(true);
            configuration.load(file);
        } catch (IOException | InvalidConfigurationException e) {
            logger.log(Level.SEVERE, "Error loading " + resourceName + "!");
            logger.log(Level.SEVERE, String.valueOf(e.getMessage()));
            logger.log(Level.SEVERE, Arrays.toString(e.getStackTrace()));
            logger.log(Level.SEVERE, "Using the built-in defaults for " + resourceName
                    + " until the file is fixed. The file itself has not been changed.");

            // Don't use a partially loaded file, fall back to defaults only
            YamlConfiguration fallback = new YamlConfiguration();
            if (defaults != null) fallback.setDefaults(defaults);
            return fallback;
        }

        // Without defaults there is nothing to update from
        if (defaults == null) return configuration;

        // No version
        if (!configuration.contains("version", true)) {
            logger.log(Level.WARNING,
                    "Config file " + resourceName + " does not have a version specified!"
            );
            logger.log(Level.WARNING, "Fundamentals will not update this config file, " +
                    "though it is recommended to manually do so.");

            return configuration;
        }

        // Has a version, check it
        int ver = configuration.getInt("version");

        // Version is higher (unknown)
        if (ver > CONFIG_VERSION) {
            logger.log(Level.WARNING,
                    "Version of config file " + resourceName
                            + " is greater than expected! "
                            + "Expected: " + CONFIG_VERSION
                            + " Got: " + ver
            );
            logger.log(Level.WARNING, "Fundamentals will not update this config file.");

            return configuration;
        }

        // Version is lower (should update)
        if (ver < CONFIG_VERSION) {
            logger.log("Updating config file " + resourceName + " with current defaults.");

            update(configuration, defaults);

            configuration.set("version", CONFIG_VERSION);

            try {
                configuration.save(file);
            } catch (IOException e) {
                logger.log(Level.SEVERE, "Error saving updated config file " + resourceName);
                logger.log(Level.SEVERE, String.valueOf(e.getMessage()));
            }

            return configuration;
        }

        // Version is same / fallback case
        return configuration;
    }

    /** Loads the default copy of {@code resourceName} in the jar, or {@code null} if it can't be read. */
    private static YamlConfiguration loadDefaults(JavaPlugin plugin, Logging logger, String resourceName) {
        try (InputStream stream = plugin.getResource(resourceName)) {
            if (stream == null) {
                logger.log(Level.SEVERE, "Default " + resourceName + " is missing from the plugin jar!");
                return null;
            }
            YamlConfiguration defaults = new YamlConfiguration();
            defaults.options().parseComments(true);
            defaults.load(new InputStreamReader(stream, StandardCharsets.UTF_8));
            return defaults;
        } catch (IOException | InvalidConfigurationException e) {
            logger.log(Level.SEVERE, "Error loading the default " + resourceName + "!");
            logger.log(Level.SEVERE, String.valueOf(e.getMessage()));
            return null;
        }
    }

    private static void update(ConfigurationSection configuration, ConfigurationSection defaults) {
        for (String key : configuration.getKeys(false).toArray(new String[0])) {
            // "removed" is where obsolete values are kept, it's not obsolete itself
            if (key.equals("removed")) continue;

            if (!defaults.contains(key)) {
                // Preserve obsolete values in a separate section
                Object value = configuration.get(key);

                configuration.set("removed." + key, value);
                configuration.set(key, null);
            }
        }

        for (String key : defaults.getKeys(false)) {
            if (defaults.isConfigurationSection(key)) {
                ConfigurationSection defaultSection =
                        defaults.getConfigurationSection(key);

                ConfigurationSection existingSection =
                        configuration.getConfigurationSection(key);

                if (existingSection == null) {
                    existingSection = configuration.createSection(key);
                }

                update(existingSection, defaultSection);
            } else if (!configuration.contains(key, true)) {
                // (ignoring defaults, or this would be true for every key that is in the defaults)
                configuration.set(key, defaults.get(key));

                configuration.setComments(key, defaults.getComments(key));
                configuration.setInlineComments(
                        key, defaults.getInlineComments(key)
                );
            }
        }
    }
}
