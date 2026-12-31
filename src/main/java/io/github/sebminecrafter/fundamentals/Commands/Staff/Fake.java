package io.github.sebminecrafter.fundamentals.Commands.Staff;

import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;

import static io.github.sebminecrafter.fundamentals.Main.config;
import static io.github.sebminecrafter.fundamentals.Main.lang;

/// `/fake join` and `/fake leave` command to fake join/leave messages
public class Fake implements FundamentalCommand {
    /// The key to be used for join messages
    private final String joinKey;
    /// The key to be used for leave messages
    private final String leaveKey;

    /// Creates a new instance of the `/fake join/leave` command
    public Fake() {
        if (config.isEnabled("chat.customjl")) {
            joinKey = "chat.join";
            leaveKey = "chat.leave";
        } else {
            joinKey = "staffcmds.fake.join";
            leaveKey = "staffcmds.fake.leave";
        }
    }

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        String name;
        if (args.length == 1) {
            name = sender.getName();
        } else if (args.length == 2) {
            name = args[1];
        } else {
            return false;
        }

        PlaceholderHelper helper = new PlaceholderHelper();
        helper.addLiteral("player", name);

        switch(args[0].toLowerCase()) {
            case "join":
                Bukkit.broadcastMessage(lang.getKey(joinKey, helper));
                break;
            case "leave":
                Bukkit.broadcastMessage(lang.getKey(leaveKey, helper));
                break;
            default:
                return false;
        }

        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length < 2) return List.of("join", "leave");
        else if (args.length < 3) return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
        return List.of();
    }
}
