package io.github.sebminecrafter.fundamentals.Commands.Staff;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static io.github.sebminecrafter.fundamentals.Main.config;
import static io.github.sebminecrafter.fundamentals.Main.lang;
import static io.github.sebminecrafter.fundamentals.Main.logger;

/// A chat channel for staff. `/staffchat <message>` sends a single message, and
/// `/staffchat` with
/// no arguments toggles sending everything a player types to staff chat.
///
public class Staffchat implements FundamentalCommand, Listener {
    /// Permission required to receive staff chat.
    private static final String PERMISSION = "fundamentals.staff.staffchat";

    /// Players that have staff chat mode on, so their normal chat goes to staff.
    /// Read from the chat thread.
    private final Set<UUID> toggled = ConcurrentHashMap.newKeySet();

    /// Creates a new `/staffchat` command handler.
    ///
    /// @param plugin the plugin instance
    ///
    public Staffchat(JavaPlugin plugin) {
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        if (args.length == 0) {
            if (!(sender instanceof Player player))
                return false;
            UUID uuid = player.getUniqueId();
            if (toggled.remove(uuid)) {
                Commands.safeSend(player, lang.getKey("staffcmds.staffchat.toggle.disable"));
            } else {
                toggled.add(uuid);
                Commands.safeSend(player, lang.getKey("staffcmds.staffchat.toggle.enable"));
            }
            return true;
        }
        send(sender.getName(), String.join(" ", args));
        return true;
    }

    /// Sends `message` to everyone online who can use staff chat, and to the
    /// console.
    ///
    /// @param name    the name of the sender
    /// @param message the message to send
    private void send(String name, String message) {
        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("player", name);
        // Typed by a player, so no colors or placeholders of its own
        helper.addLiteral("msg", message);

        logger.log(lang.getKey("staffcmds.staffchat.log", helper));
        String text = lang.getKey("staffcmds.staffchat.format", helper);
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.hasPermission(PERMISSION)) {
                Commands.safeSend(player, text);
            }
        }
    }

    /// Routes chat to staff chat for players with staff chat mode enabled.
    ///
    /// @param event the asynchronous chat event
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        if (!toggled.contains(player.getUniqueId()))
            return;

        // Lost the permission or the command was disabled since toggling, back to
        // normal chat
        if (!player.hasPermission(PERMISSION) || !config.isEnabled("cmds.staffchat")) {
            toggled.remove(player.getUniqueId());
            return;
        }

        // Canceled to prevent global chat
        event.setCancelled(true);
        send(player.getName(), event.getMessage());
    }

    /// Disables staff chat mode when a player leaves.
    ///
    /// @param event the quit event
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        toggled.remove(event.getPlayer().getUniqueId());
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        return List.of();
    }
}
