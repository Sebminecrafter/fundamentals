package io.github.sebminecrafter.fundamentals.Commands.Staff;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.FundamentalSounds;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import static io.github.sebminecrafter.fundamentals.Main.lang;
import static io.github.sebminecrafter.fundamentals.Main.logger;

///  Handles the Fundamentals {@code /staffmsg} command. 
public class Staffmsg implements FundamentalCommand {

    ///  Creates a new {@code /staffmsg} command handler. 
    public Staffmsg() {}

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        if (args.length < 2) {
            return false;
        }
        StringBuilder message = new StringBuilder();
        for (int i=1;i<args.length;i++) {
            message.append(args[i]);
            message.append(" ");
        }
        Player receiver = Bukkit.getPlayerExact(args[0]);
        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("player", sender.getName());
        helper.addLiteral("victim", args[0]);
        helper.add("msg", message.toString());
        if (receiver == null) {
            Commands.safeSend(sender, lang.getKey("msgs.offline", helper));
            return true;
        }
        Commands.safeSend(receiver, lang.getKey("staffcmds.staffmsg.player", helper));
        Commands.safeSend(sender, lang.getKey("staffcmds.staffmsg.staff", helper));
        logger.log(lang.getKey("staffcmds.staffmsg.log", helper));
        FundamentalSounds.tPSFCSimpler(receiver, "sounds.msg");
        return true;
    }
}
