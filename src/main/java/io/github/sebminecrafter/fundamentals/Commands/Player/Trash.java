package io.github.sebminecrafter.fundamentals.Commands.Player;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.List;

import static io.github.sebminecrafter.fundamentals.Main.lang;
import static io.github.sebminecrafter.fundamentals.Main.logger;

///  Handles the Fundamentals {@code /trash} command. 
public class Trash implements FundamentalCommand {

    ///  Creates a new {@code /trash} command handler. 
    public Trash() {}

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        if (!(sender instanceof Player player)) {
            Commands.safeSend(sender, lang.getKey("msgs.playeronly"));
            return true;
        }
        if (args.length != 0) {
            return false;
        }
        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("player", player.getName());
        logger.log(lang.getKey("cmds.trash.log", helper.getReplace()));
        Inventory inventory = Bukkit.createInventory(player, 27, lang.getKey("cmds.trash.title"));
        player.openInventory(inventory);
        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        return List.of();
    }
}
