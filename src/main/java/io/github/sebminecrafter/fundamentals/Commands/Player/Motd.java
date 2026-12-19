package io.github.sebminecrafter.fundamentals.Commands.Player;

import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import org.bukkit.command.CommandSender;

import java.util.List;

///  Handles the Fundamentals {@code /motd} command. 
public class Motd implements FundamentalCommand {

    ///  Creates a new {@code /motd} command handler. 
    public Motd() {}

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        io.github.sebminecrafter.fundamentals.Chat.Motd.message(sender);
        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        return List.of();
    }
}
