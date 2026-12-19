package io.github.sebminecrafter.fundamentals.Commands.Staff;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import io.github.sebminecrafter.fundamentals.IO.PlayerData.PlayerData;
import io.github.sebminecrafter.fundamentals.Main;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import static io.github.sebminecrafter.fundamentals.Main.lang;

///  Handles the Fundamentals {@code /whois} command. 
public class Whois implements FundamentalCommand {

    ///  Creates a new {@code /whois} command handler. 
    public Whois() {}

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        if (args.length != 1) return false;

        Player target = Bukkit.getPlayerExact(args[0]);

        if (target == null) {
            Commands.safeSend(sender, lang.getKey("msgs.offline"));
            return true;
        }

        PlayerData playerData = Main.playerDataStore.get(target.getUniqueId());
        PlaceholderHelper helper = new PlaceholderHelper();

        Location loc = target.getLocation();

        String position =
                loc.getBlockX() + ", " +
                loc.getBlockY() + ", " +
                loc.getBlockZ() + ", in world: " +
                target.getWorld().getName();

        helper.add("target", playerData.getName());
        helper.add("ip", playerData.getIP());
        helper.add("pos", position);

        Commands.safeSend(sender, lang.getKey("staffcmds.whois", helper.getReplace()));

        return true;
    }
}
