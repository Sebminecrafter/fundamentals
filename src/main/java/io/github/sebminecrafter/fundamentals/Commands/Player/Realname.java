package io.github.sebminecrafter.fundamentals.Commands.Player;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

import static io.github.sebminecrafter.fundamentals.Main.lang;
import static io.github.sebminecrafter.fundamentals.Main.playerDataStore;

/// The `/realname` command gets the real name of a nicknamed player
public class Realname implements FundamentalCommand {
    /// Creates a new instance of the `/realname` command
    public Realname() {
    }

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        if (args.length != 1) return false;
        String name = args[0];

        List<String> matches = new ArrayList<>();
        for (Player p : Bukkit.getOnlinePlayers()) {
            String pName = playerDataStore.get(p.getUniqueId()).getNickname();
            if (pName == null || !pName.equalsIgnoreCase(name)) continue;
            matches.add(p.getName());
        }

        PlaceholderHelper helper = new PlaceholderHelper();
        helper.addLiteral("name", name);

        if (matches.isEmpty()) {
            Commands.safeSend(sender, lang.getKey("cmds.realname.fail", helper));
            return true;
        }

        String players = String.join(", ", matches);
        helper.add("players", players);

        Commands.safeSend(sender, lang.getKey("cmds.realname.success", helper));

        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        return Bukkit.getOnlinePlayers().stream().map(Player::getCustomName).toList();
    }
}
