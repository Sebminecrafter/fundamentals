package io.github.sebminecrafter.fundamentals.Commands.Staff;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static io.github.sebminecrafter.fundamentals.Main.lang;
import static io.github.sebminecrafter.fundamentals.Main.logger;

/// Pauses public chat for everyone without
/// `fundamentals.staff.pausechat.bypass`.
/// It is only kept in memory, so chat is never paused after a restart.
///
public class Pausechat implements FundamentalCommand, Listener {
    /// Read from the chat thread, toggled from the main thread.
    private final AtomicBoolean paused = new AtomicBoolean(false);

    /// Creates a new `/pausechat` command handler.
    ///
    /// @param plugin the plugin instance
    ///
    public Pausechat(JavaPlugin plugin) {
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        if (args.length != 0)
            return false;

        // Flip it atomically, retrying if it changed between reading and setting
        boolean wasPaused;
        do {
            wasPaused = paused.get();
        } while (!paused.compareAndSet(wasPaused, !wasPaused));
        boolean nowPaused = !wasPaused;
        // The key of the lang section to use, depending on the new state
        String state = nowPaused ? "pause" : "resume";

        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("player", sender.getName());

        logger.log(lang.getKey("staffcmds.pausechat.log." + state, helper.getReplace()));
        String announcement = lang.getKey("staffcmds.pausechat.broadcast." + state, helper.getReplace());
        for (Player player : Bukkit.getOnlinePlayers()) {
            Commands.safeSend(player, announcement);
        }
        return true;
    }

    // Lowest so that the chat is canceled before global chat and other plugins
    // handle it
    /// Cancels public chat while the pause is active, except for players with
    /// bypass permission.
    ///
    /// @param event the asynchronous chat event
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent event) {
        if (!paused.get())
            return;
        Player player = event.getPlayer();
        if (player.hasPermission("fundamentals.staff.pausechat.bypass"))
            return;

        event.setCancelled(true);
        Commands.safeSend(player, lang.getKey("staffcmds.pausechat.blocked"));
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        return List.of();
    }
}
