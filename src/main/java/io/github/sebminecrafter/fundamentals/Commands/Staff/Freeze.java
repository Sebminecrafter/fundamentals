package io.github.sebminecrafter.fundamentals.Commands.Staff;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

import static io.github.sebminecrafter.fundamentals.Main.lang;
import static io.github.sebminecrafter.fundamentals.Main.logger;

/// Handles the Fundamentals `/freeze` command.
public class Freeze implements FundamentalCommand, Listener {
    /// Where each frozen player was frozen.
    /// Frozen players stay frozen if they relog, so they can't leave to get out of it.
    ///
    private final Map<UUID, Location> frozenPlayers;
    /// The {@link BukkitTask} to send messages to all frozen players
    private final BukkitTask messageTask;

    /// Creates a new `/freeze` command handler.
    /// @param plugin the main plugin instance
    ///
    public Freeze(JavaPlugin plugin) {
        this.frozenPlayers = new HashMap<>();

        Bukkit.getPluginManager().registerEvents(this, plugin);

        // Shared task for all freeze messages
        this.messageTask = Bukkit.getScheduler().runTaskTimer(plugin, this::sendMessages, 60L, 60L);
    }

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        if (args.length != 1) {
            return false;
        }
        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            Commands.safeSend(sender, lang.getKey("msgs.offline"));
            return true;
        }

        UUID uuid = target.getUniqueId();

        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("player", sender.getName());
        helper.add("victim", target.getName());

        if (frozenPlayers.remove(uuid) != null) {
            // Unfreeze

            logger.log(lang.getKey("staffcmds.freeze.log.stop", helper.getReplace()));
            Commands.safeSend(sender, lang.getKey("staffcmds.freeze.staff.stop", helper.getReplace()));
            Commands.safeSend(target, lang.getKey("staffcmds.freeze.player.stop", helper.getReplace()));
        } else {
            // Freeze
            frozenPlayers.put(uuid, target.getLocation().clone());
            sendMsg(target);

            logger.log(lang.getKey("staffcmds.freeze.log.start", helper.getReplace()));
            Commands.safeSend(sender, lang.getKey("staffcmds.freeze.staff.start", helper.getReplace()));
            Commands.safeSend(target, lang.getKey("staffcmds.freeze.player.start", helper.getReplace()));
        }
        return true;
    }

    /// Sends messages to all frozen players
    private void sendMessages() {
        for (UUID uuid : frozenPlayers.keySet()) {
            sendMsg(Bukkit.getPlayer(uuid));
        }
    }

    /// Sends an action bar message to the player telling them they are frozen
    /// @param player The player to send the message to
    ///
    private void sendMsg(Player player) {
        if (player == null || !player.isOnline())
            return;
        player.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                TextComponent.fromLegacy(lang.getKey("staffcmds.freeze.player.actionbar")));
    }

    /// Prevents frozen players from moving
    /// @param event the {@link PlayerMoveEvent}
    ///
    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        Location frozenLocation = frozenPlayers.get(player.getUniqueId());
        if (frozenLocation == null)
            return;
        Location to = event.getTo();
        // Rotation-only events are still allowed.
        if (to != null && (!Objects.equals(frozenLocation.getWorld(), to.getWorld())
                || frozenLocation.getX() != to.getX()
                || frozenLocation.getY() != to.getY()
                || frozenLocation.getZ() != to.getZ())) {
            event.setCancelled(true);
        }
    }

    /// Prevents frozen players from teleporting
    /// @param event the {@link PlayerTeleportEvent}
    ///
    @EventHandler
    public void onPlayerTeleportEvent(PlayerTeleportEvent event) {
        Player player = event.getPlayer();
        if (frozenPlayers.containsKey(player.getUniqueId())) {
            event.setCancelled(true);
        }
    }

    /// Cleans up all extra tasks and the frozen players map
    public void cleanup() {
        messageTask.cancel();
        frozenPlayers.clear();
    }
}
