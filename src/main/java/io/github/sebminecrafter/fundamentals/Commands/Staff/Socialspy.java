package io.github.sebminecrafter.fundamentals.Commands.Staff;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.*;

import static io.github.sebminecrafter.fundamentals.Main.lang;
import static io.github.sebminecrafter.fundamentals.Main.logger;

/// Handles the Fundamentals `/socialspy` command.
public class Socialspy implements FundamentalCommand, Listener {
    /// UUIDs of staff members currently receiving private-message copies.
    private final List<UUID> spyingPlayers;

    /// Creates a new `/socialspy` command handler.
    ///
    /// @param plugin the plugin instance
    ///
    public Socialspy(JavaPlugin plugin) {
        spyingPlayers = new ArrayList<>();

        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    /// Socialspy ends when the staff member leaves.
    ///
    /// @param event the quit event
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        spyingPlayers.remove(event.getPlayer().getUniqueId());
    }

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        if (!(sender instanceof Player player)) {
            Commands.safeSend(sender, lang.getKey("msgs.playeronly"));
            return true;
        }
        if (args.length != 0) {
            return false;
        }
        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("player", player.getName());
        if (spyingPlayers.contains(player.getUniqueId())) {
            logger.log(lang.getKey("staffcmds.socialspy.disable.log", helper.getReplace()));
            Commands.safeSend(player, lang.getKey("staffcmds.socialspy.disable.staff", helper.getReplace()));
            spyingPlayers.remove(player.getUniqueId());
        } else {
            logger.log(lang.getKey("staffcmds.socialspy.enable.log", helper.getReplace()));
            Commands.safeSend(player, lang.getKey("staffcmds.socialspy.enable.staff", helper.getReplace()));
            spyingPlayers.add(player.getUniqueId());
        }
        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        return List.of();
    }

    /// Sends a message to online players who currently have social spy enabled.
    ///
    /// @param message the message to send
    public void sendToSpyingPlayers(String message) {
        // Avoid concurrent modification exception by tracking offline and removing
        // after.
        List<UUID> offline = new ArrayList<>();
        for (UUID uuid : spyingPlayers) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                Commands.safeSend(player, message);
            } else {
                offline.add(uuid);
            }
        }
        spyingPlayers.removeAll(offline);
    }
}
