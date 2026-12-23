package io.github.sebminecrafter.fundamentals.Other;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static io.github.sebminecrafter.fundamentals.Main.config;
import static io.github.sebminecrafter.fundamentals.Main.logger;

/// Runs commands on a player's first join
public class FirstJoin implements Listener {
    /// A [Set] to keep track of players that have joined, to prevent running again before a data save
    private final Set<UUID> joined = new HashSet<>();

    /// Creates a new instance and registers events for first join commands
    /// @param plugin The main plugin instance
    public FirstJoin(JavaPlugin plugin) {
        Bukkit.getPluginManager().registerEvents(this, plugin);
        logger.log("Registered events for first join commands");
    }

    /// When a player joins, run configured commands
    /// @param event The [PlayerJoinEvent]
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (player.hasPlayedBefore() || joined.contains(player.getUniqueId())) return;
        joined.add(player.getUniqueId());
        List<String> commands = config.getStringList("first-join-commands");
        for (String command : commands) {
            if (command.startsWith("/")) command = command.substring(1);
            command = command.replace("%player%", player.getName()).trim();
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
        }
    }
}
