package io.github.sebminecrafter.fundamentals.Commands.Staff;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static io.github.sebminecrafter.fundamentals.Main.lang;
import static io.github.sebminecrafter.fundamentals.Main.logger;

/// Temporarily switches staff members to spectator mode and restores their
/// prior state.
public class Staffmode implements Listener, FundamentalCommand {

    /// Game modes to restore when staff mode ends.
    private final Map<UUID, GameMode> savedGameModes = new HashMap<>();
    /// Locations to restore when staff mode ends.
    private final Map<UUID, Location> savedLocations = new HashMap<>();
    /// Plugin instance used to find online players during cleanup.
    private final JavaPlugin plugin;

    /// Creates the command handler and registers its listeners.
    ///
    /// @param plugin the plugin instance
    public Staffmode(JavaPlugin plugin) {
        this.plugin = plugin;
        Bukkit.getServer().getPluginManager().registerEvents(this, plugin);
    }

    /// Enters or exits staff mode, optionally teleporting to a named player.
    ///
    /// @param sender the command sender
    /// @param args   command arguments
    /// @param label  the command label used
    /// @return {@code false} when the argument count is invalid;
    ///         otherwise {@code true}
    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        Player wantsToTpTo = null;
        if (!(sender instanceof Player player)) {
            Commands.safeSend(sender, lang.getKey("msgs.playeronly"));
            return true;
        } else if (args.length > 1) {
            return false;
        } else if (args.length == 1) {
            wantsToTpTo = Bukkit.getPlayerExact(args[0]);
            if (wantsToTpTo == null) {
                Commands.safeSend(player, lang.getKey("msgs.offline"));
                return true;
            } else if (wantsToTpTo == player) {
                Commands.safeSend(player, lang.getKey("msgs.self"));
                return true;
            }
        }

        UUID uuid = player.getUniqueId();

        if (wantsToTpTo == null) {
            if (savedGameModes.containsKey(uuid)) {
                restore(player);
                PlaceholderHelper helper = new PlaceholderHelper();
                helper.add("player", player.getName());
                Commands.safeSend(player, lang.getKey("staffcmds.staffmode.staff.exit", helper.getReplace()));
                logger.log(lang.getKey("staffcmds.staffmode.log.exit", helper.getReplace()));
            } else {
                savedGameModes.put(uuid, player.getGameMode());
                savedLocations.put(uuid, player.getLocation().clone());
                player.setGameMode(GameMode.SPECTATOR);
                PlaceholderHelper helper = new PlaceholderHelper();
                helper.add("player", player.getName());
                Commands.safeSend(player, lang.getKey("staffcmds.staffmode.staff.enter", helper.getReplace()));
                logger.log(lang.getKey("staffcmds.staffmode.log.enter", helper.getReplace()));
            }
        } else {
            // Prevent double-staffmode
            savedGameModes.putIfAbsent(uuid, player.getGameMode());
            savedLocations.putIfAbsent(uuid, player.getLocation().clone());
            player.setGameMode(GameMode.SPECTATOR);
            player.teleport(wantsToTpTo);
            PlaceholderHelper helper = new PlaceholderHelper();
            helper.add("player", player.getName());
            helper.add("victim", wantsToTpTo.getName());
            Commands.safeSend(player, lang.getKey("staffcmds.staffmode.staff.enter", helper.getReplace())
                    + lang.getKey("staffcmds.staffmode.addon", helper.getReplace()));
            logger.log(lang.getKey("staffcmds.staffmode.log.enter", helper.getReplace())
                    + lang.getKey("staffcmds.staffmode.addon", helper.getReplace()));
        }
        return true;
    }

    /// Restores a player's saved game mode and location.
    ///
    /// @param player the player to restore
    private void restore(Player player) {
        UUID uuid = player.getUniqueId();
        GameMode previousGameMode = savedGameModes.remove(uuid);
        Location previousLocation = savedLocations.remove(uuid);

        if (previousGameMode != null)
            player.setGameMode(previousGameMode);
        if (previousLocation != null)
            player.teleport(previousLocation);
    }

    /// Restores every online player who is currently in staff mode.
    public void restoreAll() {
        for (UUID uuid : new ArrayList<>(savedGameModes.keySet())) {
            Player player = plugin.getServer().getPlayer(uuid);
            if (player != null && player.isOnline()) {
                restore(player);
            }
        }
        savedGameModes.clear();
        savedLocations.clear();
    }

    /// Removes a player's saved staff-mode state without restoring it.
    ///
    /// @param player the player whose saved state should be removed
    private void removePlayer(@NonNull Player player) {
        UUID uuid = player.getUniqueId();
        savedGameModes.remove(uuid);
        savedLocations.remove(uuid);
    }

    /// Restores staff mode when an active staff member quits.
    ///
    /// @param event the quit event
    @EventHandler
    public void onPlayerQuit(@NonNull PlayerQuitEvent event) {
        Player player = event.getPlayer();
        if (savedGameModes.containsKey(player.getUniqueId())) {
            restore(player);
        }
    }

    /// Ends staff mode if another action changes the player out of spectator mode.
    ///
    /// @param event the game-mode change event
    @EventHandler
    public void onPlayerGameModeChange(@NonNull PlayerGameModeChangeEvent event) {
        Player player = event.getPlayer();
        if (player.getGameMode() != GameMode.SPECTATOR)
            return;
        if (event.getNewGameMode() == GameMode.SPECTATOR)
            return;
        if (savedGameModes.containsKey(player.getUniqueId())) {
            PlaceholderHelper helper = new PlaceholderHelper();
            helper.add("player", player.getName());
            Commands.safeSend(player, lang.getKey("staffcmds.staffmode.staff.exit", helper.getReplace()));
            logger.log(lang.getKey("staffcmds.staffmode.log.exit", helper.getReplace()));
            removePlayer(player);
        }
    }
}
