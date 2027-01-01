package io.github.sebminecrafter.fundamentals.Commands.Privileged;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;

import static io.github.sebminecrafter.fundamentals.Main.config;
import static io.github.sebminecrafter.fundamentals.Main.lang;

/// The `/fart` command allows you to let it rip
public class Fart implements FundamentalCommand {
    /// Creates an instance of the `/fart` command
    public Fart() {
    }

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        if (!(sender instanceof Player player)) {
            Commands.safeSend(sender, lang.getKey("msgs.playeronly"));
            return true;
        }
        if (args.length != 0) return false;

        int dist = config.getInt("fart-distance");
        PlaceholderHelper helper = new PlaceholderHelper();
        helper.addLiteral("player", player.getName());

        player.getWorld().createExplosion(player.getLocation(), 0, false, false, player);

        Commands.safeSend(player, lang.getKey("cmds.fart.player", helper));
        player.getNearbyEntities(dist, dist, dist).forEach(entity -> {
            if (!(entity instanceof Player nearby)) return;
            Commands.safeSend(nearby, lang.getKey("cmds.fart.others", helper));
        });

        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        return List.of();
    }
}
