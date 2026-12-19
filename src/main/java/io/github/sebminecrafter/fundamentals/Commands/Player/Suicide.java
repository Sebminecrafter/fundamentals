package io.github.sebminecrafter.fundamentals.Commands.Player;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;

import static io.github.sebminecrafter.fundamentals.Main.lang;
import static io.github.sebminecrafter.fundamentals.Main.logger;

///  Handles the Fundamentals {@code /suicide} command. 
public class Suicide implements FundamentalCommand {

    ///  Creates a new {@code /suicide} command handler. 
    public Suicide() {}

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        if (args.length > 0) return false;
        if (!(sender instanceof Player player)) {
            Commands.safeSend(sender, lang.getKey("msgs.playeronly"));
            return true;
        }
        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("player", player.getName());
        Commands.safeSend(player, lang.getKey("cmds.suicide.msg", helper.getReplace()));
        logger.log(lang.getKey("cmds.suicide.log", helper.getReplace()));
        player.setHealth(0);
        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        return List.of();
    }
}
