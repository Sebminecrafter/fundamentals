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

public class Freeze implements FundamentalCommand, Listener {
    /** Frozen players stay frozen if they relog, so they can't leave to get out of it. */
    private final Set<UUID> frozenPlayers;
    private final BukkitTask messageTask;

    public Freeze(JavaPlugin plugin) {
        this.frozenPlayers = new HashSet<>();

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

        if (frozenPlayers.remove(uuid)) {
            // Unfreeze

            logger.log(lang.getKey("staffcmds.freeze.log.stop", helper.getReplace()));
            Commands.safeSend(sender, lang.getKey("staffcmds.freeze.staff.stop", helper.getReplace()));
            Commands.safeSend(target, lang.getKey("staffcmds.freeze.player.stop", helper.getReplace()));
        } else {
            // Freeze
            frozenPlayers.add(uuid);
            sendMsg(target);

            logger.log(lang.getKey("staffcmds.freeze.log.start", helper.getReplace()));
            Commands.safeSend(sender, lang.getKey("staffcmds.freeze.staff.start", helper.getReplace()));
            Commands.safeSend(target, lang.getKey("staffcmds.freeze.player.start", helper.getReplace()));
        }
        return true;
    }

    private void sendMessages() {
        for (UUID uuid : frozenPlayers) {
            sendMsg(Bukkit.getPlayer(uuid));
        }
    }

    private void sendMsg(Player player) {
        if (player == null || !player.isOnline()) return;
        player.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacy(lang.getKey("staffcmds.freeze.player.actionbar")));
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (!frozenPlayers.contains(player.getUniqueId())) return;
        Location from = event.getFrom();
        Location to = event.getTo();
        // Only block pos changes, not cam
        if (to != null && (from.getX() != to.getX() || from.getY() != to.getY() || from.getZ() != to.getZ())) {
            Location corrected = from.clone();
            corrected.setYaw(to.getYaw());
            corrected.setPitch(to.getPitch());
            event.setTo(corrected);
        }
    }

    @EventHandler
    public void onPlayerTeleportEvent(PlayerTeleportEvent event) {
        Player player = event.getPlayer();
        if (frozenPlayers.contains(player.getUniqueId())) {
            event.setCancelled(true);
        }
    }

    public void cleanup() {
        messageTask.cancel();
        frozenPlayers.clear();
    }
}
