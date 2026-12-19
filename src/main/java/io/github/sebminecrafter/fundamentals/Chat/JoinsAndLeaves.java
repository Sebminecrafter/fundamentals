package io.github.sebminecrafter.fundamentals.Chat;

import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import static io.github.sebminecrafter.fundamentals.Main.lang;

/// Custom join/leave messages
public class JoinsAndLeaves implements Listener {
    /// Creates and registers listeners for custom joins/leaves
    /// @param plugin The main plugin instance
    ///
    public JoinsAndLeaves(JavaPlugin plugin) {
        // Register events
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    /// Custom join messages
    /// @param event The {@link PlayerJoinEvent}
    ///
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("player", player.getName());

        if (player.hasPlayedBefore()) {
            event.setJoinMessage(lang.getKey("chat.join", helper.getReplace()));
        } else {
            event.setJoinMessage(lang.getKey("chat.firstjoin", helper.getReplace()));
        }
    }

    /// Custom leave messages
    /// @param event The {@link PlayerQuitEvent}
    ///
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("player", player.getName());

        event.setQuitMessage(lang.getKey("chat.leave", helper.getReplace()));
    }
}
