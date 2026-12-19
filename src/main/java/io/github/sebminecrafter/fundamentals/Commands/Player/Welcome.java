package io.github.sebminecrafter.fundamentals.Commands.Player;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import static io.github.sebminecrafter.fundamentals.Main.lang;
import static io.github.sebminecrafter.fundamentals.Main.logger;

/// Handles the Fundamentals `/welcome` command.
public class Welcome implements FundamentalCommand, Listener {
    /// Used for the console, which has no UUID
    private static final UUID CONSOLE = new UUID(0, 0);

    /// Who has welcomed each newcomer, so the same welcomer can't welcome the same newcomer again.
    /// A newcomer is removed when they quit, since they are no longer new after that.
    ///
    private final Map<UUID, Set<UUID>> welcomedBy = new HashMap<>();

    /// Creates a new `/welcome` command handler.
    /// @param plugin the plugin instance
    ///
    public Welcome(JavaPlugin plugin) {
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    /// Remove player from `.welcomedBy` on quit
    /// @param event The {@link PlayerQuitEvent}
    ///
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        welcomedBy.remove(event.getPlayer().getUniqueId());
    }

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        if (args.length != 1) {
            return false;
        }
        if (Objects.equals(args[0], sender.getName())) {
            Commands.safeSend(sender, lang.getKey("msgs.self"));
            return true;
        }
        Player player = Bukkit.getPlayerExact(args[0]);
        if (player == null) {
            Commands.safeSend(sender, lang.getKey("msgs.offline"));
            return true;
        }
        if (player.hasPlayedBefore()) {
            Commands.safeSend(sender, lang.getKey("cmds.welcome.hasplayedbefore"));
            return true;
        }
        UUID welcomer = sender instanceof Player senderPlayer ? senderPlayer.getUniqueId() : CONSOLE;
        if (!welcomedBy.computeIfAbsent(player.getUniqueId(), _ -> new HashSet<>()).add(welcomer)) {
            Commands.safeSend(sender, lang.getKey("cmds.welcome.alreadywelcomed"));
            return true;
        }
        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("player", sender.getName());
        helper.add("other", player.getName());
        logger.log(lang.getKey("cmds.welcome.log", helper.getReplace()));
        Bukkit.broadcastMessage(lang.getKey("cmds.welcome.send", helper.getReplace()));
        return true;
    }
}
