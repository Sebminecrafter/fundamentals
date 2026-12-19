package io.github.sebminecrafter.fundamentals.Commands.Player;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static io.github.sebminecrafter.fundamentals.Main.lang;
import static io.github.sebminecrafter.fundamentals.Main.logger;

///  Handles the Fundamentals {@code /helpop} command.
public class HelpOp implements FundamentalCommand {

    ///  Creates a new {@code /helpop} command handler.
    public HelpOp() {}

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        if (args.length < 1) return false;

        Map<String, String> placeholders = Collections.singletonMap("player", sender.getName());
        Map<String, String> literals = Collections.singletonMap("message", String.join(" ", args));

        String text = lang.getKey("cmds.helpop", placeholders, literals);
        // Send to console
        logger.log(text);
        // Send to player
        Commands.safeSend(sender, text);
        // Send to staff
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!(player.equals(sender)) && player.hasPermission("fundamentals.staff.helper")) {
                Commands.safeSend(player, text);
            }
        }
        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        return List.of();
    }
}
