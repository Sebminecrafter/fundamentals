package io.github.sebminecrafter.fundamentals.Commands.Player;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.Commands.Staff.Socialspy;
import io.github.sebminecrafter.fundamentals.IO.FundamentalSounds;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import io.github.sebminecrafter.fundamentals.Main;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static io.github.sebminecrafter.fundamentals.Main.*;

/// Handles the Fundamentals `/msg` command.
public class Msg implements FundamentalCommand, Listener {
    /// The [Ignore] instance
    private final Ignore ignore;
    /// The [Socialspy] instance
    private final Socialspy socialspy;
    /// Map of which player last messaged who
    private final Map<UUID, UUID> lastMessaged;

    /// Creates a new `/msg` command handler.
    /// @param plugin the plugin instance
    /// @param ignore the ignore instance
    /// @param socialspy the socialspy instance
    public Msg(Plugin plugin, Ignore ignore, Socialspy socialspy) {
        this.ignore = ignore;
        this.socialspy = socialspy;
        this.lastMessaged = new HashMap<>();

        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    /// Removes players who quit from `.lastMessaged`
    /// @param event The [PlayerQuitEvent]
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        lastMessaged.remove(event.getPlayer().getUniqueId());
    }

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        if (!(sender instanceof Player player)) {
            Commands.safeSend(sender, lang.getKey("msgs.playeronly"));
            return true;
        }
        if (args.length < 2) {
            return false;
        }
        if (playerDataStore.get(player.getUniqueId()).isMuted()) {
            Commands.safeSend(player, lang.getKey("msgs.muted"));
            return true;
        }
        StringBuilder message = new StringBuilder();
        for (int i=1;i<args.length;i++) {
            message.append(args[i]);
            message.append(" ");
        }
        Player receiver = Bukkit.getPlayerExact(args[0]);
        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("player", sender.getName());
        if (receiver == null) {
            helper.addLiteral("other", args[0]);
            Commands.safeSend(sender, lang.getKey("msgs.offline", helper));
            return true;
        }
        helper.add("other", receiver.getName());
        if (ignore.isIgnoring(receiver.getUniqueId(), player.getUniqueId())) {
            Commands.safeSend(sender, lang.getKey("msgs.ignored"));
            return true;
        }
        if (!playerDataStore.get(receiver.getUniqueId()).getMsgToggle()) {
            Commands.safeSend(sender, lang.getKey("cmds.msg.toggled", helper.getReplace()));
            return true;
        }
        if (Main.chat.notAllowed(message.toString(), player)) return true;

        // Add to last messaged (and remove previous value)
        lastMessaged.remove(receiver.getUniqueId());
        lastMessaged.remove(player.getUniqueId());
        lastMessaged.put(receiver.getUniqueId(), player.getUniqueId());
        lastMessaged.put(player.getUniqueId(), receiver.getUniqueId());

        Map<String, String> literals = Map.of("msg", Main.chat.formatPlayerText(player, message.toString().strip()));
        Commands.safeSend(receiver, lang.getKey("cmds.msg.receive", helper.getReplace(), literals));
        Commands.safeSend(sender, lang.getKey("cmds.msg.send", helper.getReplace(), literals));
        logger.log(lang.getKey("cmds.msg.log", helper.getReplace(), literals));
        FundamentalSounds.tPSFCSimpler(receiver, "sounds.msg");
        socialspy.sendToSpyingPlayers(lang.getKey("staffcmds.socialspy.msg", helper.getReplace(), literals));
        return true;
    }

    /// Gets which player the player known by `uuid` last messaged
    /// @param uuid The player's [UUID]
    /// @return The [UUID] of the player they last messaged
    public UUID getLastMessaged(UUID uuid) {
        return lastMessaged.get(uuid);
    }
}
