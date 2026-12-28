package io.github.sebminecrafter.fundamentals.Commands.Staff;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import io.github.sebminecrafter.fundamentals.IO.PlayerData.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import static io.github.sebminecrafter.fundamentals.Main.*;

/// Mute command, mutes players
public class Mute implements FundamentalCommand {
    /// Creates a new instance of the mute command
    public Mute() {
    }

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        if (args.length != 1) return false;
        Player target = Bukkit.getPlayerExact(args[0]);

        if (target == null) {
            Commands.safeSend(sender, lang.getKey("msgs.offline"));
            return true;
        }

        PlayerData targetData = playerDataStore.get(target.getUniqueId());

        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("player", sender.getName());
        helper.add("victim", target.getName());

        if (targetData.isMuted()) {
            targetData.setMuted(false);
            Commands.safeSend(sender, lang.getKey("staffcmds.mute.unmute.staff", helper.getReplace()));
            logger.log(lang.getKey("staffcmds.mute.unmute.log", helper.getReplace()));
        } else {
            targetData.setMuted(true);
            Commands.safeSend(sender, lang.getKey("staffcmds.mute.mute.staff", helper.getReplace()));
            logger.log(lang.getKey("staffcmds.mute.mute.log", helper.getReplace()));
        }

        return true;
    }
}
