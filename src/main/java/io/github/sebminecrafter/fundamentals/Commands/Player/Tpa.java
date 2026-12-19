package io.github.sebminecrafter.fundamentals.Commands.Player;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.*;
import io.github.sebminecrafter.fundamentals.IO.PlayerData.PlayerData;
import io.github.sebminecrafter.fundamentals.Main;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static io.github.sebminecrafter.fundamentals.Main.*;

/// Handles the Fundamentals `/tpa` command.
public class Tpa implements FundamentalCommand, Listener {
    /// Pending teleport requests, keyed by receiver UUID.
    private final HashMap<UUID, UUID> tparequests;
    /// Pending bring-here requests, keyed by receiver UUID.
    private final HashMap<UUID, UUID> tpahererequests;
    /// Expiration tasks for teleport requests, keyed by receiver UUID.
    private final HashMap<UUID, BukkitTask> tpatasks;
    /// Expiration tasks for bring-here requests, keyed by receiver UUID.
    private final HashMap<UUID, BukkitTask> tpaheretasks;
    /// Ignore-list service used to reject blocked requests.
    private final Ignore ignore;

    /// Creates a new `/tpa` command handler.
    ///
    /// @param plugin the plugin instance
    /// @param ignore the ignore dependency
    ///
    public Tpa(JavaPlugin plugin, Ignore ignore) {
        this.tparequests = new HashMap<>();
        this.tpahererequests = new HashMap<>();
        this.tpatasks = new HashMap<>();
        this.tpaheretasks = new HashMap<>();
        this.ignore = ignore;

        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    /// Drops requests sent to or by a player who leaves, so nothing is left waiting
    /// for them.
    ///
    /// @param event the player quit event
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();

        // As the receiver
        tparequests.remove(uuid);
        cancelTask(tpatasks, uuid);
        tpahererequests.remove(uuid);
        cancelTask(tpaheretasks, uuid);

        // As the sender
        UUID tpaReceiver = findKeyByValue(tparequests, uuid);
        if (tpaReceiver != null) {
            tparequests.remove(tpaReceiver);
            cancelTask(tpatasks, tpaReceiver);
        }
        UUID tpaHereReceiver = findKeyByValue(tpahererequests, uuid);
        if (tpaHereReceiver != null) {
            tpahererequests.remove(tpaHereReceiver);
            cancelTask(tpaheretasks, tpaHereReceiver);
        }
    }

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        if (!(sender instanceof Player executor)) {
            Commands.safeSend(sender, lang.getKey("msgs.playeronly"));
            return true;
        }
        switch (label.toLowerCase()) {
            case "tpa" -> {
                Player player;
                if (args.length != 1) {
                    return false;
                } else {
                    player = Bukkit.getPlayerExact(args[0]);
                    if (player == null) {
                        Commands.safeSend(sender, lang.getKey("msgs.offline"));
                        return true;
                    } else if (player == executor) {
                        Commands.safeSend(sender, lang.getKey("msgs.self"));
                        return true;
                    } else if (ignore.isIgnoring(player.getUniqueId(), executor.getUniqueId())) {
                        Commands.safeSend(sender, lang.getKey("msgs.ignored"));
                        return true;
                    }
                }
                if (onCooldown(executor))
                    return true;
                sendTpRequest(executor, player);
                return true;
            }
            case "tpahere" -> {
                if (!config.isEnabled("cmds.tpahere")) {
                    Commands.safeSend(sender, lang.getKey("msgs.disabled"));
                    return true;
                }
                Player player;
                if (args.length != 1) {
                    return false;
                } else {
                    player = Bukkit.getPlayerExact(args[0]);
                    if (player == null) {
                        Commands.safeSend(sender, lang.getKey("msgs.offline"));
                        return true;
                    } else if (player == executor) {
                        Commands.safeSend(sender, lang.getKey("msgs.self"));
                        return true;
                    } else if (ignore.isIgnoring(player.getUniqueId(), executor.getUniqueId())) {
                        Commands.safeSend(sender, lang.getKey("msgs.ignored"));
                        return true;
                    }
                }
                if (onCooldown(executor))
                    return true;
                sendTpHereRequest(executor, player);
                return true;
            }
            case "tpaccept" -> {
                if (args.length != 0) {
                    return false;
                }
                acceptTpRequest(executor);
                return true;
            }
            case "tpdeny" -> {
                if (args.length != 0) {
                    return false;
                }
                denyTpRequest(executor);
                return true;
            }
            case "tpacancel" -> {
                if (args.length != 0) {
                    return false;
                }
                removeTpRequest(executor);
                return true;
            }
        }
        return false;
    }

    /// Checks the player's teleport-request cooldown and sends its remaining time.
    ///
    /// @param player the player to check
    /// @return {@code true} when the player is still on cooldown
    private boolean onCooldown(Player player) {
        int cooldown = config.getInt("tpa.cooldown");
        long remaining = Cooldowns.remainingSeconds("tpa", player.getUniqueId(), cooldown);
        if (remaining <= 0)
            return false;

        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("secs", Long.toString(remaining));
        Commands.safeSend(player, lang.getKey("msgs.cooldown", helper.getReplace()));
        return true;
    }

    /// Creates a request for the receiver to teleport to the sender.
    ///
    /// @param sender   the player making the request
    /// @param receiver the player asked to teleport
    private void sendTpRequest(Player sender, Player receiver) {
        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("player", sender.getName());
        helper.add("other", receiver.getName());
        PlayerData data = playerDataStore.get(receiver.getUniqueId());
        if (data != null && !data.getTpToggle()) {
            Commands.safeSend(sender, lang.getKey("cmds.tpa.toggled", helper.getReplace()));
            return;
        }
        if (tparequests.containsValue(sender.getUniqueId()) ||
                tpahererequests.containsValue(sender.getUniqueId())) {
            Commands.safeSend(sender, lang.getKey("cmds.tpa.multiple", helper.getReplace()));
        } else {
            Cooldowns.start("tpa", sender.getUniqueId(), config.getInt("tpa.cooldown"));
            supersedeIncomingRequests(receiver);
            tparequests.put(receiver.getUniqueId(), sender.getUniqueId());
            logger.log(lang.getKey("cmds.tpa.request.tpa.log", helper.getReplace()));
            Commands.safeSend(sender, lang.getKey("cmds.tpa.request.tpa.sent", helper.getReplace()));
            FundamentalSounds.tPSFCSimpler(receiver, "sounds.tpa-receive");
            Commands.safeSend(receiver, lang.getKey("cmds.tpa.request.tpa.receive", helper.getReplace()));

            if (data != null && data.getTpAuto()) {
                acceptTpRequest(receiver);
            } else {
                BukkitTask task = Bukkit.getScheduler().runTaskLater(Main.getPlugin(Main.class),
                        () -> expireTpRequest(receiver.getUniqueId(), sender.getUniqueId()),
                        config.getInt("tpa.expiresafter"));
                tpatasks.put(receiver.getUniqueId(), task);
            }
        }
    }

    /// Creates a request for the receiver to teleport to the sender's location.
    ///
    /// @param sender   the player making the request
    /// @param receiver the player asked to teleport
    private void sendTpHereRequest(Player sender, Player receiver) {
        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("player", sender.getName());
        helper.add("other", receiver.getName());
        PlayerData data = playerDataStore.get(receiver.getUniqueId());
        if (data != null && !data.getTpToggle()) {
            Commands.safeSend(sender, lang.getKey("cmds.tpa.toggled", helper.getReplace()));
            return;
        }
        if (tparequests.containsValue(sender.getUniqueId()) ||
                tpahererequests.containsValue(sender.getUniqueId())) {
            Commands.safeSend(sender, lang.getKey("cmds.tpa.multiple", helper.getReplace()));
        } else {
            Cooldowns.start("tpa", sender.getUniqueId(), config.getInt("tpa.cooldown"));
            supersedeIncomingRequests(receiver);
            tpahererequests.put(receiver.getUniqueId(), sender.getUniqueId());
            logger.log(lang.getKey("cmds.tpa.request.tpahere.log", helper.getReplace()));
            Commands.safeSend(sender, lang.getKey("cmds.tpa.request.tpahere.sent", helper.getReplace()));
            FundamentalSounds.tPSFCSimpler(receiver, "sounds.tpa-receive");
            Commands.safeSend(receiver, lang.getKey("cmds.tpa.request.tpahere.receive", helper.getReplace()));

            BukkitTask task = Bukkit.getScheduler().runTaskLater(Main.getPlugin(Main.class),
                    () -> expireTpHereRequest(receiver.getUniqueId(), sender.getUniqueId()),
                    config.getInt("tpa.expiresafter"));
            tpaheretasks.put(receiver.getUniqueId(), task);
        }
    }

    /// Expires a teleport request if it is still the active request for the
    /// receiver.
    ///
    /// @param receiverUuid the UUID of the request receiver
    /// @param senderUuid   the UUID of the request sender
    private void expireTpRequest(UUID receiverUuid, UUID senderUuid) {
        if (!senderUuid.equals(tparequests.get(receiverUuid)))
            return;

        PlaceholderHelper helper = new PlaceholderHelper();
        Player sender = Bukkit.getPlayer(senderUuid);
        Player receiver = Bukkit.getPlayer(receiverUuid);

        if (sender != null)
            helper.add("player", sender.getName());
        if (receiver != null)
            helper.add("other", receiver.getName());

        logger.log(lang.getKey("cmds.tpa.expired.log", helper.getReplace()));
        if (sender != null)
            Commands.safeSend(sender, lang.getKey("cmds.tpa.expired.sent", helper.getReplace()));
        if (receiver != null)
            Commands.safeSend(receiver, lang.getKey("cmds.tpa.expired.receive", helper.getReplace()));

        tparequests.remove(receiverUuid);
        tpatasks.remove(receiverUuid);
    }

    /// Expires a bring-here request if it is still the active request for the
    /// receiver.
    ///
    /// @param receiverUuid the UUID of the request receiver
    /// @param senderUuid   the UUID of the request sender
    private void expireTpHereRequest(UUID receiverUuid, UUID senderUuid) {
        if (!senderUuid.equals(tpahererequests.get(receiverUuid)))
            return;

        PlaceholderHelper helper = new PlaceholderHelper();
        Player sender = Bukkit.getPlayer(senderUuid);
        Player receiver = Bukkit.getPlayer(receiverUuid);

        if (sender != null)
            helper.add("player", sender.getName());
        if (receiver != null)
            helper.add("other", receiver.getName());

        logger.log(lang.getKey("cmds.tpa.expired.log", helper.getReplace()));
        if (sender != null)
            Commands.safeSend(sender, lang.getKey("cmds.tpa.expired.sent", helper.getReplace()));
        if (receiver != null)
            Commands.safeSend(receiver, lang.getKey("cmds.tpa.expired.receive", helper.getReplace()));

        tpahererequests.remove(receiverUuid);
        tpaheretasks.remove(receiverUuid);
    }

    /// Cancels the sender's pending request, if one exists.
    ///
    /// @param sender the player whose request should be cancelled
    private void removeTpRequest(Player sender) {
        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("player", sender.getName());

        UUID receiverUuid = findKeyByValue(tparequests, sender.getUniqueId());
        UUID hereReceiverUuid = findKeyByValue(tpahererequests, sender.getUniqueId());

        if (receiverUuid != null) {
            Player receiver = Bukkit.getPlayer(receiverUuid);
            if (receiver != null) {
                helper.add("other", receiver.getName());
            }
            logger.log(lang.getKey("cmds.tpa.cancelled.log", helper.getReplace()));
            Commands.safeSend(sender, lang.getKey("cmds.tpa.cancelled.sent", helper.getReplace()));
            if (receiver != null) {
                Commands.safeSend(receiver, lang.getKey("cmds.tpa.cancelled.receive", helper.getReplace()));
            }
            cancelTask(tpatasks, receiverUuid);
            tparequests.remove(receiverUuid);
        } else if (hereReceiverUuid != null) {
            Player receiver = Bukkit.getPlayer(hereReceiverUuid);
            if (receiver != null) {
                helper.add("other", receiver.getName());
            }
            logger.log(lang.getKey("cmds.tpa.cancelled.log", helper.getReplace()));
            Commands.safeSend(sender, lang.getKey("cmds.tpa.cancelled.sent", helper.getReplace()));
            if (receiver != null) {
                Commands.safeSend(receiver, lang.getKey("cmds.tpa.cancelled.receive", helper.getReplace()));
            }
            cancelTask(tpaheretasks, hereReceiverUuid);
            tpahererequests.remove(hereReceiverUuid);
        } else {
            Commands.safeSend(sender, lang.getKey("cmds.tpa.none"));
        }
    }

    /// Finds the key associated with a value in a UUID map.
    ///
    /// @param map   the map to search
    /// @param value the value to find
    /// @return the matching key, or {@code null} if there is no match
    private UUID findKeyByValue(HashMap<UUID, UUID> map, UUID value) {
        for (Map.Entry<UUID, UUID> entry : map.entrySet()) {
            if (entry.getValue().equals(value))
                return entry.getKey();
        }
        return null;
    }

    /// Accepts the receiver's pending request and starts its teleport countdown.
    ///
    /// @param receiver the player accepting the request
    private void acceptTpRequest(Player receiver) {
        PlaceholderHelper helper = new PlaceholderHelper();
        int countdownTime = config.getInt("tpa.delay");
        helper.add("player", receiver.getName());
        helper.add("secs", Integer.toString(countdownTime));

        if (tparequests.containsKey(receiver.getUniqueId())) {
            Player requester = Bukkit.getPlayer(tparequests.get(receiver.getUniqueId()));
            if (requester == null) {
                Commands.safeSend(receiver, lang.getKey("msgs.offline"));
                cancelTask(tpatasks, receiver.getUniqueId());
                tparequests.remove(receiver.getUniqueId());
                return;
            }
            helper.add("other", requester.getName());
            logger.log(lang.getKey("cmds.tpa.accepted.log", helper.getReplace()));
            Commands.safeSend(receiver, lang.getKey("cmds.tpa.accepted.sent", helper.getReplace()));
            Commands.safeSend(requester, lang.getKey("cmds.tpa.accepted.receive", helper.getReplace()));
            cancelTask(tpatasks, receiver.getUniqueId());
            tparequests.remove(receiver.getUniqueId());
            Commands.safeSend(requester, lang.getKey("cmds.tpa.teleporting", helper.getReplace()));
            TeleportCountdown teleportCountdown = new TeleportCountdown(requester, receiver.getLocation(),
                    countdownTime);
            teleportCountdown.start(seconds -> sendCountdownActionBar(requester, seconds),
                    () -> Commands.safeSend(requester, lang.getKey("msgs.tpcancelled")));
        } else if (tpahererequests.containsKey(receiver.getUniqueId())) {
            Player requester = Bukkit.getPlayer(tpahererequests.get(receiver.getUniqueId()));
            if (requester == null) {
                Commands.safeSend(receiver, lang.getKey("msgs.offline"));
                cancelTask(tpaheretasks, receiver.getUniqueId());
                tpahererequests.remove(receiver.getUniqueId());
                return;
            }
            helper.add("other", requester.getName());
            logger.log(lang.getKey("cmds.tpa.accepted.log", helper.getReplace()));
            Commands.safeSend(receiver, lang.getKey("cmds.tpa.accepted.sent", helper.getReplace()));
            Commands.safeSend(requester, lang.getKey("cmds.tpa.accepted.receive", helper.getReplace()));
            cancelTask(tpaheretasks, receiver.getUniqueId());
            tpahererequests.remove(receiver.getUniqueId());
            Commands.safeSend(receiver, lang.getKey("cmds.tpa.teleporting", helper.getReplace()));
            TeleportCountdown teleportCountdown = new TeleportCountdown(receiver, requester.getLocation(),
                    countdownTime);
            teleportCountdown.start(seconds -> sendCountdownActionBar(receiver, seconds),
                    () -> Commands.safeSend(receiver, lang.getKey("msgs.tpcancelled")));
        } else {
            Commands.safeSend(receiver, lang.getKey("cmds.tpa.none"));
        }
    }

    /// Denies the receiver's pending request and notifies the requester when
    /// online.
    ///
    /// @param receiver the player denying the request
    private void denyTpRequest(Player receiver) {
        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("player", receiver.getName());
        if (tparequests.containsKey(receiver.getUniqueId())) {
            Player requester = Bukkit.getPlayer(tparequests.get(receiver.getUniqueId()));
            if (requester != null) {
                helper.add("other", requester.getName());
            }
            logger.log(lang.getKey("cmds.tpa.denied.log", helper.getReplace()));
            Commands.safeSend(receiver, lang.getKey("cmds.tpa.denied.sent", helper.getReplace()));
            if (requester != null) {
                Commands.safeSend(requester, lang.getKey("cmds.tpa.denied.receive", helper.getReplace()));
            }
            cancelTask(tpatasks, receiver.getUniqueId());
            tparequests.remove(receiver.getUniqueId());
        } else if (tpahererequests.containsKey(receiver.getUniqueId())) {
            Player requester = Bukkit.getPlayer(tpahererequests.get(receiver.getUniqueId()));
            if (requester != null) {
                helper.add("other", requester.getName());
            }
            logger.log(lang.getKey("cmds.tpa.denied.log", helper.getReplace()));
            Commands.safeSend(receiver, lang.getKey("cmds.tpa.denied.sent", helper.getReplace()));
            if (requester != null) {
                Commands.safeSend(requester, lang.getKey("cmds.tpa.denied.receive", helper.getReplace()));
            }
            cancelTask(tpaheretasks, receiver.getUniqueId());
            tpahererequests.remove(receiver.getUniqueId());
        } else {
            Commands.safeSend(receiver, lang.getKey("cmds.tpa.none"));
        }
    }

    /// Removes incoming requests for a receiver and notifies their senders.
    ///
    /// @param receiver the player receiving the replacement request
    private void supersedeIncomingRequests(Player receiver) {
        UUID id = receiver.getUniqueId();
        UUID oldTpa = tparequests.remove(id);
        cancelTask(tpatasks, id);
        UUID oldTpaHere = tpahererequests.remove(id);
        cancelTask(tpaheretasks, id);
        for (UUID oldSender : new UUID[] { oldTpa, oldTpaHere }) {
            if (oldSender == null)
                continue;
            Player old = Bukkit.getPlayer(oldSender);
            if (old == null)
                continue;
            PlaceholderHelper helper = new PlaceholderHelper();
            helper.add("other", receiver.getName());
            Commands.safeSend(old, lang.getKey("cmds.tpa.replaced", helper.getReplace()));
        }
    }

    /// Cancels and removes a scheduled request-expiration task.
    ///
    /// @param taskMap the task map to update
    /// @param uuid    the receiver UUID whose task should be cancelled
    private void cancelTask(HashMap<UUID, BukkitTask> taskMap, UUID uuid) {
        BukkitTask task = taskMap.remove(uuid);
        if (task != null)
            task.cancel();
    }

    /// Sends a countdown to the player via the action bar
    ///
    /// @param p       The {@link Player} to send the countdown to
    /// @param seconds The current count of seconds left in the countdown
    ///
    private void sendCountdownActionBar(Player p, int seconds) {
        PlaceholderHelper countdownHelper = new PlaceholderHelper();
        countdownHelper.add("secs", String.valueOf(seconds));
        p.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                TextComponent.fromLegacy(lang.getKey("cmds.tpa.countdown", countdownHelper.getReplace())));
    }
}
