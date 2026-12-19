package io.github.sebminecrafter.fundamentals;

import io.github.sebminecrafter.fundamentals.Chat.GlobalChat;
import io.github.sebminecrafter.fundamentals.Chat.Motd;
import io.github.sebminecrafter.fundamentals.Checks.OpChecker;
import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.Player.Homes;
import io.github.sebminecrafter.fundamentals.Commands.Staff.Freeze;
import io.github.sebminecrafter.fundamentals.Commands.Staff.Skull;
import io.github.sebminecrafter.fundamentals.Commands.Player.Ignore;
import io.github.sebminecrafter.fundamentals.Commands.Staff.Staffmode;
import io.github.sebminecrafter.fundamentals.IO.Config;
import io.github.sebminecrafter.fundamentals.IO.Lang;
import io.github.sebminecrafter.fundamentals.IO.Logging;
import io.github.sebminecrafter.fundamentals.IO.OfflinePlayerCache;
import io.github.sebminecrafter.fundamentals.IO.PlayerData.PlayerDataStore;
import io.github.sebminecrafter.fundamentals.Checks.UpdateChecker;
import io.github.sebminecrafter.fundamentals.Other.ServerMotd;
import org.bstats.bukkit.Metrics;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

/// The main instance for Fundamentals
public final class Main extends JavaPlugin {
    /// Plugin ID for bStats
    public final static int pluginId = 34782;
    /// Shared {@link Logging} logger instance
    public static Logging logger;
    /// Shared {@link Lang} instance
    public static Lang lang;
    /// Shared {@link Config} instance
    public static Config config;
    /// Shared {@link PlayerDataStore} instance
    public static PlayerDataStore playerDataStore;
    /// Shared {@link GlobalChat} instance
    public static GlobalChat chat;
    /// Shared {@link Commands} instance
    public static Commands commands;
    /// Shared {@link UpdateChecker} instance
    public static UpdateChecker updateChecker;
    /// Shared {@link OfflinePlayerCache} instance
    public static OfflinePlayerCache offlinePlayerCache;
    /// {@link OpChecker} instance
    private OpChecker opchecker;
    /// bStats {@link Metrics}
    private Metrics metrics;

    /// Creates a new instance of Fundamentals
    public Main() {
        super();
    }

    @Override
    public void onEnable() {
        // Startup message
        getLogger().info("====================");
        getLogger().info("Fundamentals");
        getLogger().info("by Sebminecrafter");
        getLogger().info("version " + getDescription().getVersion());
        getLogger().info("====================");

        // Create folder if it doesn't exist
        if (getDataFolder().mkdirs()) {
            getLogger().info("Plugin folder created.");
        }

        // Create objects
        logger = new Logging(this);
        lang = new Lang(this);
        config = new Config(this);
        try {
            playerDataStore = new PlayerDataStore(this);
        } catch (java.io.IOException e) {
            logger.log(java.util.logging.Level.SEVERE, "Could not create playerdata folder, disabling. Error:" + e.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        commands = new Commands(this);
        chat = new GlobalChat(this, (Ignore) commands.getCommand("ignore"));
        updateChecker = new UpdateChecker(this, "fundamentalswastaken");
        offlinePlayerCache = new OfflinePlayerCache(this);

        if (config.isEnabled("chat.motd")) new Motd(this);
        if (config.isEnabled("server-motd")) new ServerMotd(this) ;

        // Start checks
        if (config.isEnabled("checks.opchecker")) {
            opchecker = new OpChecker(this);
        }
        if (config.isEnabled("checks.updatechecker")) {
            if (config.isEnabled("checks.autoupdate")) {
                updateChecker.update(null);
            } else {
                updateChecker.check();
            }
        }

        // Register all commands
        getDescription().getCommands().keySet().forEach(commandName -> {
            PluginCommand command = getCommand(commandName);
            if (command != null) {
                command.setExecutor(commands);
                command.setTabCompleter(commands);
            }
        });

        // Register bStats metrics
        metrics = new Metrics(this, pluginId);

        logger.log(lang.getKey("started"));
    }

    @Override
    public void onDisable() {
        // Stop tasks
        if (opchecker != null) opchecker.stopTask();
        if (metrics != null) metrics.shutdown();

        if (playerDataStore != null) playerDataStore.saveAll();

        if (commands != null) {
            // Persist data that is only written on change/quit
            if (commands.getCommand("home") instanceof Homes h) h.saveAll();

            // Cleanup commands
            if (commands.getCommand("staffmode") instanceof Staffmode s) s.restoreAll();
            if (commands.getCommand("freeze")    instanceof Freeze f)    f.cleanup();
            if (commands.getCommand("skull")     instanceof Skull sk)    sk.cleanup();
        }

        if (offlinePlayerCache != null) offlinePlayerCache.close();

        if (logger != null) {
            if (lang != null) logger.log(lang.getKey("stopped"));
            // Close logger
            logger.closeFileHandler();
        }

        // Null statics
        logger = null;
        lang = null;
        config = null;
        playerDataStore = null;
        chat = null;
        commands = null;
        updateChecker = null;
        offlinePlayerCache = null;
    }

    /**
     * Get the name of the Fundamentals plugin jar
     * @return The name of the current Fundamentals jar, as a {@link String}
     */
    public String getJarName() {
        return getFile().getName();
    }
}
