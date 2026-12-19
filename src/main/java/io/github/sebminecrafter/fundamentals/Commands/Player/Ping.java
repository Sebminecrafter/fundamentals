package io.github.sebminecrafter.fundamentals.Commands.Player;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import static io.github.sebminecrafter.fundamentals.Main.lang;

///  Handles the Fundamentals {@code /ping} command. 
public class Ping implements FundamentalCommand {

    ///  Creates a new {@code /ping} command handler. 
    public Ping() {}

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        if (args.length > 1) {
            return false;
        }
        Player target;
        PlaceholderHelper helper = new PlaceholderHelper();
        // Self ping
        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                return false;
            }
            target = player;
            helper.add("ping", String.valueOf(target.getPing()));
            Commands.safeSend(sender, lang.getKey("cmds.ping.self", helper.getReplace()));
        } else { // Other ping
            target = Bukkit.getPlayerExact(args[0]);
            if (target == null) {
                Commands.safeSend(sender, lang.getKey("msgs.offline"));
                return true;
            }
            helper.add("ping", String.valueOf(target.getPing()));
            helper.add("player", target.getName());
            Commands.safeSend(sender, lang.getKey("cmds.ping.other", helper.getReplace()));
        }
        return true;
    }
}
