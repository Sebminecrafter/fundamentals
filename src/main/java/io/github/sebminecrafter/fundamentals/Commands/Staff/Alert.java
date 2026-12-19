package io.github.sebminecrafter.fundamentals.Commands.Staff;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.FundamentalSounds;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;

import static io.github.sebminecrafter.fundamentals.Main.lang;
import static io.github.sebminecrafter.fundamentals.Main.logger;

/// Sends an alert and sound to every online player who can use {@code /alert}.
///  Handles the Fundamentals {@code /alert} command. 
public class Alert implements FundamentalCommand {
    /// New instance of alert command
    public Alert() {}

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        if (args.length < 1) return false;

        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("player", sender.getName());
        helper.addLiteral("msg", String.join(" ", args));

        logger.log(lang.getKey("staffcmds.alert.log", helper));
        String text = lang.getKey("staffcmds.alert.format", helper);
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.hasPermission("fundamentals.staff.alert")) {
                Commands.safeSend(player, text);
                FundamentalSounds.tPSFCSimpler(player, "sounds.alert");
            }
        }
        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        return List.of();
    }
}
