package io.github.sebminecrafter.fundamentals.Checks;

import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.ServerCommandEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;
import java.util.logging.Level;

import static io.github.sebminecrafter.fundamentals.Main.lang;
import static io.github.sebminecrafter.fundamentals.Main.logger;
import static org.bukkit.Bukkit.getServer;

/// Tracks operator status and logs operator commands and status changes.
public class OpChecker implements Listener {

    /// Periodic task that checks online players for operator status changes.
    private final BukkitTask task;
    /// Last observed operator status for each online player.
    private final Map<UUID, Boolean> opStatus;

    /// Creates the checker, registers event listeners, and starts periodic checks.
    ///
    /// @param plugin the plugin instance used to register listeners and
    ///               schedule checks
    public OpChecker(JavaPlugin plugin) {
        this.opStatus = new HashMap<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            opStatus.put(player.getUniqueId(), player.isOp());
        }

        // Enable listener
        getServer().getPluginManager().registerEvents(this, plugin);

        this.task = Bukkit.getScheduler().runTaskTimer(
                plugin,
                this::checkForOps,
                0L,
                100L);
    }

    /// Removes a quitting player from the status cache.
    ///
    /// @param event the quit event
    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        opStatus.remove(event.getPlayer().getUniqueId());
    }

    /// Logs player commands that grant or revoke operator status.
    ///
    /// @param event the command preprocessing event
    @EventHandler
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        String cmd = event.getMessage();
        String player = event.getPlayer().getName();

        String type = opCommandType(cmd);
        if (type == null) {
            return;
        }

        PlaceholderHelper helper = new PlaceholderHelper();
        helper.addLiteral("cmd", cmd);
        helper.add("executor", player);

        logger.logBoth(Level.WARNING, lang.getKey("ops.player." + type, helper));
    }

    /// Logs console commands that grant or revoke operator status.
    ///
    /// @param event the server command event
    @EventHandler
    public void onServerCommand(ServerCommandEvent event) {
        String cmd = event.getCommand();
        String type = opCommandType(cmd);
        if (type == null) {
            return;
        }

        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("cmd", cmd);

        logger.logBoth(lang.getKey("ops.console." + type, helper.getReplace()));
    }

    /// Identifies whether a command grants or revokes operator status.
    ///
    /// @param commandLine the command text to inspect
    /// @return {@code "op"}, {@code "deop"}, or {@code null} for other commands
    static String opCommandType(String commandLine) {
        String cmd = commandLine.strip().toLowerCase(Locale.ROOT);
        if (cmd.startsWith("/"))
            cmd = cmd.substring(1).stripLeading();
        if (cmd.startsWith("minecraft:"))
            cmd = cmd.substring("minecraft:".length());
        if (cmd.startsWith("op "))
            return "op";
        if (cmd.startsWith("deop "))
            return "deop";
        return null;
    }

    /// Compares the operator status of online players with their previous status.
    public void checkForOps() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            boolean current = player.isOp();
            boolean previous = opStatus.getOrDefault(player.getUniqueId(), current);
            if (current != previous) {
                PlaceholderHelper helper = new PlaceholderHelper();
                helper.add("player", player.getName());
                if (current) {
                    logger.logBoth(Level.WARNING, lang.getKey("ops.detect.op", helper.getReplace()));
                } else {
                    logger.logBoth(Level.WARNING, lang.getKey("ops.detect.deop", helper.getReplace()));
                }
            }
            opStatus.put(player.getUniqueId(), current);
        }
    }

    /// Cancels the periodic operator-status check.
    public void stopTask() {
        if (task != null) {
            task.cancel();
        }
    }
}
