package io.github.sebminecrafter.fundamentals.Commands.Staff;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;

import static io.github.sebminecrafter.fundamentals.Main.lang;
import static io.github.sebminecrafter.fundamentals.Main.logger;

///  Handles the Fundamentals {@code /more} command. 
public class More implements FundamentalCommand {

    ///  Creates a new {@code /more} command handler. 
    public More() {}

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        if (!(sender instanceof Player player)) {
            Commands.safeSend(sender, lang.getKey("msgs.playeronly"));
            return true;
        }

        ItemStack item = player.getInventory().getItemInMainHand();

        int amount;
        if (args.length == 0) {
            amount = item.getMaxStackSize();
        } else if (args.length == 1) {
            try {
                amount = item.getAmount() + Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                Commands.safeSend(sender, lang.getKey("msgs.invalid"));
                return true;
            }
        } else {
            return false;
        }
        amount = Math.clamp(amount, 0, 99);

        if (item.getType().isAir()) {
            Commands.safeSend(player, lang.getKey("msgs.no-item"));
            return true;
        }

        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("player", player.getName());
        helper.add("item", item.getType().name());
        helper.add("amount", Integer.toString(item.getAmount()));
        helper.add("newamount", Integer.toString(amount));

        item.setAmount(amount);

        logger.log(lang.getKey("staffcmds.more.log", helper.getReplace()));
        Commands.safeSend(player, lang.getKey("staffcmds.more.staff", helper.getReplace()));

        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        return List.of();
    }
}
