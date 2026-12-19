package io.github.sebminecrafter.fundamentals.Commands.Staff;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import org.bukkit.Bukkit;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import static io.github.sebminecrafter.fundamentals.Main.lang;
import static io.github.sebminecrafter.fundamentals.Main.logger;

///  Handles the Fundamentals {@code /heal} command. 
public class Heal implements FundamentalCommand {

    ///  Creates a new {@code /heal} command handler. 
    public Heal() {}

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        Player player;
        if (args.length > 1) {
            return false;
        } else if (args.length == 1) {
            player = Bukkit.getPlayerExact(args[0]);
        } else {
            if (!(sender instanceof Player)) return false;
            player = (Player) sender;
        }
        if (player == null) {
            Commands.safeSend(sender, lang.getKey("msgs.offline"));
            return true;
        }
        AttributeInstance healthAttribute = player.getAttribute(Attribute.MAX_HEALTH);
        double health = 20;
        if (healthAttribute != null) {
            health = healthAttribute.getValue();
        }
        player.setHealth(health);
        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("player", sender.getName());
        helper.add("victim", player.getName());
        Commands.safeSend(sender, lang.getKey("staffcmds.heal.staff", helper.getReplace()));
        logger.log(lang.getKey("staffcmds.heal.log", helper.getReplace()));
        return true;
    }
}
