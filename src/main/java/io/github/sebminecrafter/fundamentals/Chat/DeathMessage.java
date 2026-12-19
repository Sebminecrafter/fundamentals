package io.github.sebminecrafter.fundamentals.Chat;

import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.plugin.Plugin;

import java.util.regex.Pattern;

import static io.github.sebminecrafter.fundamentals.Main.lang;

/// Listens for death events to allow for custom death messages
public class DeathMessage implements Listener {
    /// Creates and registers listeners for death messages
    /// @param plugin The main plugin instance
    ///
    public DeathMessage(Plugin plugin) {
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    /// Event handler for death messages
    /// @param event The death event
    ///
    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();

        String playerName = player.getName();
        String deathMsg = event.getDeathMessage();

        deathMsg = deathMsg == null ? "" : deathMsg;
        deathMsg = deathMsg.replaceFirst(Pattern.quote(playerName), "");
        deathMsg = deathMsg.trim();

        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("player", playerName);
        helper.addLiteral("death", deathMsg);

        event.setDeathMessage(lang.getKey("chat.death", helper));
    }
}
