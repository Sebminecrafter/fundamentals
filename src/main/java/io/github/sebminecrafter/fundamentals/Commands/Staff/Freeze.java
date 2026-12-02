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
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

import static io.github.sebminecrafter.fundamentals.Main.lang;
import static io.github.sebminecrafter.fundamentals.Main.logger;

public class Freeze implements FundamentalCommand, Listener {
    /**
     * Frozen players stay frozen if they relog, so they can't leave to get out of
     * it.
     */
    private final Set<FrozenState> frozenPlayers;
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

        FrozenState frozenState = getFrozenState(uuid);
        if (frozenState != null) {
            frozenPlayers.remove(frozenState);
            // Unfreeze

            logger.log(lang.getKey("staffcmds.freeze.log.stop", helper.getReplace()));
            Commands.safeSend(sender, lang.getKey("staffcmds.freeze.staff.stop", helper.getReplace()));
            Commands.safeSend(target, lang.getKey("staffcmds.freeze.player.stop", helper.getReplace()));
        } else {
            // Freeze
            frozenPlayers.add(new FrozenState(target, uuid, target.getLocation().clone()));
            sendMsg(target);

            logger.log(lang.getKey("staffcmds.freeze.log.start", helper.getReplace()));
            Commands.safeSend(sender, lang.getKey("staffcmds.freeze.staff.start", helper.getReplace()));
            Commands.safeSend(target, lang.getKey("staffcmds.freeze.player.start", helper.getReplace()));
        }
        return true;
    }

    private void sendMessages() {
        for (FrozenState frozenState : frozenPlayers) {
            sendMsg(frozenState.player());
        }
    }

    private FrozenState getFrozenState(UUID uuid) {
        return frozenPlayers.stream()
                .filter(frozenState -> frozenState.uuid().equals(uuid))
                .findFirst()
                .orElse(null);
    }

    private void sendMsg(Player player) {
        if (player == null || !player.isOnline())
            return;
        player.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                TextComponent.fromLegacy(lang.getKey("staffcmds.freeze.player.actionbar")));
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        FrozenState frozenState = getFrozenState(player.getUniqueId());
        if (frozenState != null) {
            frozenPlayers.remove(frozenState);
            frozenPlayers.add(new FrozenState(player, frozenState.uuid(), frozenState.location()));
        }
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        FrozenState frozenState = getFrozenState(player.getUniqueId());
        if (frozenState == null)
            return;
        Location to = event.getTo();
        // Only block pos changes, not cam
        Location frozenLocation = frozenState.location();
        if (to != null && (!Objects.equals(frozenLocation.getWorld(), to.getWorld())
                || frozenLocation.getX() != to.getX()
                || frozenLocation.getY() != to.getY()
                || frozenLocation.getZ() != to.getZ())) {
            Location corrected = frozenLocation.clone();
            corrected.setYaw(to.getYaw());
            corrected.setPitch(to.getPitch());
            event.setTo(corrected);
        }
    }

    @EventHandler
    public void onPlayerTeleportEvent(PlayerTeleportEvent event) {
        Player player = event.getPlayer();
        if (getFrozenState(player.getUniqueId()) != null) {
            event.setCancelled(true);
        }
    }

    public void cleanup() {
        messageTask.cancel();
        frozenPlayers.clear();
    }
}

record FrozenState(Player player, UUID uuid, Location location) {
    FrozenState {
        location = location.clone();
    }
}