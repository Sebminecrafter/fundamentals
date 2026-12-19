package io.github.sebminecrafter.fundamentals.Commands.Player;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.Cooldowns;
import io.github.sebminecrafter.fundamentals.IO.Locations.Location;
import io.github.sebminecrafter.fundamentals.IO.Locations.Warp;
import io.github.sebminecrafter.fundamentals.IO.Locations.WarpStorage;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import io.github.sebminecrafter.fundamentals.IO.TeleportCountdown;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import java.util.logging.Level;

import static io.github.sebminecrafter.fundamentals.Main.*;

/// Handles the Fundamentals `/warps` command.
public class Warps implements FundamentalCommand {
    /// Persistent warp storage, or {@code null} if loading failed.
    private WarpStorage storage;
    /// Warps currently available to commands.
    private final Map<String, Warp> warps = new HashMap<>();

    /// Creates a new `/warps` command handler.
    ///
    /// @param plugin the plugin instance
    ///
    public Warps(JavaPlugin plugin) {
        Path dataFolder = Path.of(plugin.getDataFolder().toString());

        try {
            this.storage = new WarpStorage(dataFolder);
            // Load all persisted warps into memory on startup.
            warps.putAll(storage.load());
            logger.log("Loaded warps storage (" + warps.size() + " warps).");
        } catch (IOException | RuntimeException e) {
            this.storage = null;
            logger.logBoth(Level.SEVERE, "Failed to load warps storage:");
            logger.logBoth(Level.SEVERE,
                    e.getMessage()
                            + " " +
                            Arrays.toString(e.getStackTrace()));
        }
    }

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        if (!(sender instanceof Player player)) {
            Commands.safeSend(sender, lang.getKey("msgs.playeronly"));
            return true;
        }
        if (storage == null) {
            Commands.safeSend(sender, lang.getKey("cmds.warp.error"));
            return true;
        }
        switch (label.toLowerCase()) {
            case "listwarps", "warps" -> {
                if (args.length != 0)
                    return false;
                if (!warps.isEmpty()) {
                    StringBuilder message = new StringBuilder(lang.getKey("cmds.warp.list"));
                    boolean i = false;
                    for (String warp : warps.keySet()) {
                        String text = warp;
                        if (i)
                            text = ", " + text;
                        else
                            i = true;
                        message.append(text);
                    }
                    Commands.safeSend(player, message.toString());
                } else {
                    Commands.safeSend(player, lang.getKey("cmds.warp.nowarps"));
                }
            }
            case "warp" -> {
                if (args.length != 1)
                    return false;
                int cooldown = config.getInt("warp.cooldown");
                long remaining = Cooldowns.remainingSeconds("warp", player.getUniqueId(), cooldown);
                if (remaining > 0) {
                    PlaceholderHelper cooldownHelper = new PlaceholderHelper();
                    cooldownHelper.add("secs", Long.toString(remaining));
                    Commands.safeSend(player, lang.getKey("msgs.cooldown", cooldownHelper.getReplace()));
                    return true;
                }
                Warp warp = warps.get(args[0]);
                PlaceholderHelper helper = new PlaceholderHelper();
                int warpDelay = config.getInt("warp.delay");

                helper.addLiteral("warp", args[0]);
                helper.add("secs", Integer.toString(warpDelay));
                if (warp != null) {
                    World world = Bukkit.getWorld(warp.world());
                    if (world == null) {
                        Commands.safeSend(player, lang.getKey("cmds.warp.worldmissing", helper));
                        return true;
                    }
                    org.bukkit.Location destination = new org.bukkit.Location(world, warp.x(), warp.y(), warp.z(),
                            warp.yaw(), warp.pitch());

                    Cooldowns.start("warp", player.getUniqueId(), cooldown);
                    Commands.safeSend(player, lang.getKey("cmds.warp.teleporting", helper));
                    TeleportCountdown teleportCountdown = new TeleportCountdown(player, destination, warpDelay);
                    teleportCountdown.start(
                            seconds -> sendCountdownActionBar(player, seconds),
                            () -> Commands.safeSend(player, lang.getKey("msgs.tpcancelled")));
                } else {
                    Commands.safeSend(player, lang.getKey("cmds.warp.missing", helper));
                }
            }
            case "setwarp" -> {
                if (args.length != 1)
                    return false;
                PlaceholderHelper helper = new PlaceholderHelper();
                helper.addLiteral("warp", args[0]);
                if (!player.hasPermission("fundamentals.staff.setwarp")) {
                    Commands.safeSend(player, lang.getKey("msgs.noperms"));
                    return true;
                }
                int maxWarps = config.getInt("warp.max");
                long owned = warps.values().stream()
                        .filter(w -> player.getUniqueId().equals(w.owner()))
                        .count();
                if (warps.containsKey(args[0])) {
                    Commands.safeSend(player, lang.getKey("cmds.warp.conflict", helper));
                } else if (maxWarps >= 0 && owned >= maxWarps
                        && !player.hasPermission("fundamentals.staff.warps.unlimited")) {
                    helper.add("max", Integer.toString(maxWarps));
                    Commands.safeSend(player, lang.getKey("cmds.warp.max", helper));
                } else {
                    org.bukkit.Location loc = player.getLocation();
                    warps.put(args[0], new Warp(
                            new Location(
                                    player.getWorld().getUID(), // World - World UUID
                                    loc.getX(), loc.getY(), loc.getZ(), // X, Y, Z - Block position
                                    loc.getYaw(), loc.getPitch() // Yaw, Pitch - Camera angle
                            ), player.getUniqueId()));
                    saveWarps();
                    Commands.safeSend(player, lang.getKey("cmds.warp.set", helper));
                    helper.add("player", player.getName());
                    logger.log(lang.getKey("cmds.warp.setlog", helper));
                }
            }
            case "delwarp" -> {
                if (args.length != 1)
                    return false;
                PlaceholderHelper helper = new PlaceholderHelper();
                helper.addLiteral("warp", args[0]);
                Warp existing = warps.get(args[0]);
                if (existing != null
                        && !player.getUniqueId().equals(existing.owner())
                        && !player.hasPermission("fundamentals.staff.delwarp")) {
                    Commands.safeSend(player, lang.getKey("msgs.noperms"));
                    return true;
                }
                if (existing != null) {
                    warps.remove(args[0]);
                    saveWarps();
                    Commands.safeSend(player, lang.getKey("cmds.warp.deleted", helper));
                    helper.add("player", player.getName());
                    logger.log(lang.getKey("cmds.warp.deletedlog", helper));
                } else {
                    Commands.safeSend(player, lang.getKey("cmds.warp.missing", helper));
                }
            }
        }
        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        return warps.keySet().stream().toList();
    }

    /// Persists the current warp map when storage is available.
    private void saveWarps() {
        if (storage == null)
            return;
        try {
            storage.save(warps);
        } catch (RuntimeException e) {
            logger.logBoth(Level.SEVERE, "Failed to save warps: " + e.getMessage());
        }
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
                TextComponent.fromLegacy(lang.getKey("cmds.warp.countdown", countdownHelper.getReplace())));
    }
}
