package io.github.sebminecrafter.fundamentals.Commands.Player;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.Cooldowns;
import io.github.sebminecrafter.fundamentals.IO.Locations.Location;
import io.github.sebminecrafter.fundamentals.IO.Locations.JsonLocationStorage;
import io.github.sebminecrafter.fundamentals.IO.Locations.PlayerLocations;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import io.github.sebminecrafter.fundamentals.IO.TeleportCountdown;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import java.util.logging.Level;

import static io.github.sebminecrafter.fundamentals.Main.*;

/// Handles the Fundamentals `/homes` command.
public class Homes implements FundamentalCommand, Listener {
    /// The {@link JsonLocationStorage} instance
    private JsonLocationStorage storage = null;
    /// A map of player UUIDs to {@link PlayerLocations} instances
    private final Map<UUID, PlayerLocations> cache = new HashMap<>();

    /// Creates a new `/homes` command handler.
    /// @param plugin the plugin instance
    ///
    public Homes(JavaPlugin plugin) {
        Path folder = Path.of(plugin.getDataFolder().toString(), "homes");

        try {
            this.storage = new JsonLocationStorage(folder);
            logger.log("Loaded home storage.");
        } catch (IOException e) {
            logger.logBoth(Level.SEVERE, "Failed to load home storage:");
            logger.logBoth(Level.SEVERE,
                    e.getMessage()
                            + " " +
                            Arrays.toString(e.getStackTrace()));
            return;
        }
        Bukkit.getPluginManager().registerEvents(this, plugin);
        logger.log("Registered events for homes.");
    }

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        if (!(sender instanceof Player player)) {
            Commands.safeSend(sender, lang.getKey("msgs.playeronly"));
            return true;
        }
        if (storage == null) {
            Commands.safeSend(sender, lang.getKey("cmds.home.error"));
            return true;
        }
        PlayerLocations playerLocations = cache.get(player.getUniqueId());
        if (playerLocations == null) {
            playerLocations = loadHomes(player.getUniqueId());
            if (playerLocations == null) {
                Commands.safeSend(player, lang.getKey("cmds.home.error"));
                return true;
            }
        }
        Map<String, Location> homes = playerLocations.getHomes();
        switch (label.toLowerCase()) {
            case "listhomes", "homes" -> {
                if (args.length != 0)
                    return false;
                if (!homes.isEmpty()) {
                    StringBuilder message = new StringBuilder(lang.getKey("cmds.home.list"));
                    boolean i = false;
                    for (String home : homes.keySet()) {
                        String text = home;
                        if (i)
                            text = ", " + text;
                        else
                            i = true;
                        message.append(text);
                    }
                    Commands.safeSend(player, message.toString());
                } else {
                    Commands.safeSend(player, lang.getKey("cmds.home.nohomes"));
                }
            }
            case "home" -> {
                if (args.length != 1)
                    return false;
                int cooldown = config.getInt("home.cooldown");
                long remaining = Cooldowns.remainingSeconds("home", player.getUniqueId(), cooldown);
                if (remaining > 0) {
                    PlaceholderHelper cooldownHelper = new PlaceholderHelper();
                    cooldownHelper.add("secs", Long.toString(remaining));
                    Commands.safeSend(player, lang.getKey("msgs.cooldown", cooldownHelper.getReplace()));
                    return true;
                }
                Location home = homes.get(args[0]);
                PlaceholderHelper helper = new PlaceholderHelper();
                int homeDelay = config.getInt("home.delay");
                helper.addLiteral("home", args[0]);
                helper.add("secs", Integer.toString(homeDelay));

                if (home != null) {
                    World world = Bukkit.getWorld(home.world());
                    if (world == null) {
                        Commands.safeSend(player, lang.getKey("cmds.home.worldmissing", helper));
                        return true;
                    }
                    org.bukkit.Location destination = new org.bukkit.Location(world, home.x(), home.y(), home.z(),
                            home.yaw(), home.pitch());

                    Cooldowns.start("home", player.getUniqueId(), cooldown);
                    Commands.safeSend(player, lang.getKey("cmds.home.teleporting", helper));
                    TeleportCountdown teleportCountdown = new TeleportCountdown(player, destination, homeDelay);
                    teleportCountdown.start(
                            seconds -> sendCountdownActionBar(player, seconds),
                            () -> Commands.safeSend(player, lang.getKey("msgs.tpcancelled"))
                    );
                } else {
                    Commands.safeSend(player, lang.getKey("cmds.home.missing", helper));
                }
            }
            case "sethome" -> {
                if (args.length != 1)
                    return false;
                PlaceholderHelper helper = new PlaceholderHelper();
                helper.addLiteral("home", args[0]);
                if (homes.containsKey(args[0])) {
                    Commands.safeSend(player, lang.getKey("cmds.home.conflict", helper));
                } else if (homes.size() >= config.getInt("home.max")) {
                    helper.add("max", Integer.toString(config.getInt("home.max")));
                    Commands.safeSend(player, lang.getKey("cmds.home.max", helper));
                } else {
                    org.bukkit.Location loc = player.getLocation();
                    homes.put(args[0], new Location(
                            player.getWorld().getUID(),         // World      - World UUID
                            loc.getX(), loc.getY(), loc.getZ(), // X, Y, Z    - Block position
                            loc.getYaw(), loc.getPitch()        // Yaw, Pitch - Camera angle
                    ));
                    saveHomes(player.getUniqueId());
                    Commands.safeSend(player, lang.getKey("cmds.home.set", helper));
                    helper.add("player", player.getName());
                    logger.log(lang.getKey("cmds.home.setlog", helper));
                }
            }
            case "delhome" -> {
                if (args.length != 1)
                    return false;
                PlaceholderHelper helper = new PlaceholderHelper();
                helper.addLiteral("home", args[0]);
                if (homes.containsKey(args[0])) {
                    homes.remove(args[0]);
                    saveHomes(player.getUniqueId());
                    Commands.safeSend(player, lang.getKey("cmds.home.deleted", helper));
                    helper.add("player", player.getName());
                    logger.log(lang.getKey("cmds.home.deletedlog", helper));
                } else {
                    Commands.safeSend(player, lang.getKey("cmds.home.missing", helper));
                }
            }
        }
        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) return List.of();
        PlayerLocations playerLocations = cache.get(player.getUniqueId());
        if (playerLocations == null) return List.of();
        return playerLocations.getHomes().keySet().stream().toList();
    }

    /// Loads player homes on join
    /// @param event The {@link PlayerJoinEvent}
    ///
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (loadHomes(player.getUniqueId()) != null) {
            logger.log("Loaded homes for player " + player.getName());
        }
    }

    /// Clear player homes from cache on quit
    /// @param event The {@link PlayerQuitEvent}
    ///
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        saveHomes(uuid);
        cache.remove(uuid);
        logger.log("Saved homes for player " + player.getName());
    }

    /// Loads homes for a given player's {@link UUID}
    /// @param uuid The {@link UUID} of the player
    /// @return The loaded {@link PlayerLocations} instance
    ///
    private PlayerLocations loadHomes(UUID uuid) {
        try {
            PlayerLocations locations = storage.load(uuid);
            cache.put(uuid, locations);
            return locations;
        } catch (RuntimeException e) {
            logger.logBoth(Level.SEVERE, "Failed to load homes for " + uuid + ": " + e.getMessage());
            return null;
        }
    }

    /// Saves a player's homes
    /// @param uuid The {@link UUID} of the player
    ///
    private void saveHomes(UUID uuid) {
        PlayerLocations locations = cache.get(uuid);
        if (locations == null) return;
        try {
            storage.save(uuid, locations);
        } catch (RuntimeException e) {
            logger.logBoth(Level.SEVERE, "Failed to save homes for " + uuid + ": " + e.getMessage());
        }
    }

    /// Saves homes for all online players
    public void saveAll() {
        if (storage == null) return;
        for (UUID uuid : new ArrayList<>(cache.keySet())) {
            saveHomes(uuid);
        }
    }

    /// Sends a countdown to the player via the action bar
    /// @param p The {@link Player} to send the countdown to
    /// @param seconds The current count of seconds left in the countdown
    ///
    private void sendCountdownActionBar(Player p, int seconds) {
        PlaceholderHelper countdownHelper = new PlaceholderHelper();
        countdownHelper.add("secs", String.valueOf(seconds));
        p.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacy(lang.getKey("cmds.home.countdown", countdownHelper.getReplace())));
    }
}
