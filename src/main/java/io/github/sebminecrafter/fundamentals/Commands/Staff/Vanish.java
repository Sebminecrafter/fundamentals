package io.github.sebminecrafter.fundamentals.Commands.Staff;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static io.github.sebminecrafter.fundamentals.Main.lang;
import static io.github.sebminecrafter.fundamentals.Main.logger;

/// Vanish command, hides you from players
/// @see <a href="https://www.youtube.com/watch?v=560zlhHov6Q">Spigot Plugin Development - 27 - Vanish Plugin</a>
/// @see Player#hidePlayer(Plugin, Player)
public class Vanish implements FundamentalCommand, Listener {
    /// The list of currently vanished players
    private final List<UUID> vanishedPlayers = new ArrayList<>();
    /// The plugin instance
    private final Plugin plugin;

    /// Creates and registers listeners for the `/vanish` command
    /// @param plugin The main plugin instance
    public Vanish(Plugin plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        Player target;
        if (args.length == 0 && sender instanceof Player p) {
            target = p;
        } else if (args.length == 1) {
            target = Bukkit.getPlayerExact(args[0]);
        } else {
            return false;
        }
        if (target == null) {
            Commands.safeSend(sender, lang.getKey("msgs.offline"));
            return true;
        }

        boolean other = !target.equals(sender);

        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("player", sender.getName());
        helper.add("target", target.getName());

        if (vanishedPlayers.contains(target.getUniqueId())) {
            vanishedPlayers.remove(target.getUniqueId());
            for (Player player : Bukkit.getOnlinePlayers()) {
                player.showPlayer(plugin, target);
            }
            Commands.safeSend(sender, lang.getKey("staffcmds.vanish.disable." + (other ? "other" : "self"), helper.getReplace()));
            logger.log(lang.getKey("staffcmds.vanish.disable.log", helper.getReplace()));
        } else {
            vanishedPlayers.add(target.getUniqueId());
            for (Player player : Bukkit.getOnlinePlayers()) {
                player.hidePlayer(plugin, target);
            }
            Commands.safeSend(sender, lang.getKey("staffcmds.vanish.enable." + (other ? "other" : "self"), helper.getReplace()));
            logger.log(lang.getKey("staffcmds.vanish.enable.log", helper.getReplace()));
        }

        return true;
    }

    /// Hides vanished players from new players who join
    /// @param event The [PlayerJoinEvent]
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        for (UUID u : vanishedPlayers) {
            Player player = Bukkit.getPlayer(u);
            if (player == null) continue;
            event.getPlayer().hidePlayer(plugin, player);
        }
    }

    /// Removes players from vanished list when they leave
    /// @param event The [PlayerQuitEvent]
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        vanishedPlayers.remove(event.getPlayer().getUniqueId());
    }
}
