package io.github.sebminecrafter.fundamentals.Chat;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import io.github.sebminecrafter.fundamentals.IO.Time;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

import static io.github.sebminecrafter.fundamentals.Main.lang;

/// Shows a message to a player when they join
public class Motd implements Listener {
    /// Creates a new {@code Motd} instance and registers listeners
    /// @param plugin The main plugin instance
    ///
    public Motd(JavaPlugin plugin) {
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    /// Sends players the motd when they join
    /// @param event The {@link PlayerJoinEvent}
    ///
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        message(player);
    }

    /// Sends the motd to a {@link CommandSender}
    /// @param sender The {@link CommandSender} to send the message to
    ///
    public static void message(CommandSender sender) {
        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("player", sender.getName());
        helper.add("time", Time.now());

        Commands.safeSend(sender, lang.getKey("motd", helper.getReplace()));
    }
}
