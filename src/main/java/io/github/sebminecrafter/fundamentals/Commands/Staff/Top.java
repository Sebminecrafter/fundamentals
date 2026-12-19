package io.github.sebminecrafter.fundamentals.Commands.Staff;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import static io.github.sebminecrafter.fundamentals.Main.lang;
import static io.github.sebminecrafter.fundamentals.Main.logger;

///  Handles the Fundamentals {@code /top} command. 
public class Top implements FundamentalCommand {

    ///  Creates a new {@code /top} command handler. 
    public Top() {}

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        Player target;
        if (args.length == 0) {
            if (!(sender instanceof Player p)) return false;
            target = p;
        } else if (args.length == 1) {
            target = Bukkit.getPlayerExact(args[0]);
        } else {
            return false;
        }
        if (target == null) {
            Commands.safeSend(sender, lang.getKey("msgs.offline"));
            return true;
        }
        World targetWorld = target.getWorld();
        Block block = targetWorld.getHighestBlockAt(target.getLocation());
        Block above_1 = block.getLocation().add(0, 1, 0).getBlock();
        Block above_2 = block.getLocation().add(0, 2, 0).getBlock();

        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("player", sender.getName());
        helper.add("target", target.getName());
        helper.add("x", Integer.toString(above_1.getX()));
        helper.add("y", Integer.toString(above_1.getY()));
        helper.add("z", Integer.toString(above_1.getZ()));

        if (above_1.isPassable() && above_2.isPassable()) {
            target.teleport(above_1.getLocation());
            logger.log(lang.getKey("staffcmds.top.log", helper.getReplace()));
            Commands.safeSend(sender, lang.getKey("staffcmds.top.staff", helper.getReplace()));
            return true;
        }
        Commands.safeSend(sender, lang.getKey("staffcmds.top.fail", helper.getReplace()));
        return true;
    }
}
