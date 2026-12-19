package io.github.sebminecrafter.fundamentals.Commands.Staff;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.generator.WorldInfo;

import java.util.List;

import static io.github.sebminecrafter.fundamentals.Main.lang;
import static io.github.sebminecrafter.fundamentals.Main.logger;

///  Handles the Fundamentals {@code /world} command. 
public class World implements FundamentalCommand {

    ///  Creates a new {@code /world} command handler. 
    public World() {}

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        if (!(sender instanceof Player player)) {
            Commands.safeSend(sender, lang.getKey("msgs.playeronly"));
            return true;
        }
        if (args.length != 1) return false;
        org.bukkit.World world = Bukkit.getWorld(args[0]);
        if (world == null) {
            Commands.safeSend(sender, lang.getKey("msgs.invalid"));
            return true;
        }

        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("player", player.getName());
        helper.add("world", world.getName());

        logger.log(lang.getKey("staffcmds.world.log", helper.getReplace()));
        Commands.safeSend(player, lang.getKey("staffcmds.world.staff", helper.getReplace()));

        player.teleport(world.getSpawnLocation());
        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        return Bukkit.getWorlds().stream()
                .map(WorldInfo::getName).toList();
    }
}
