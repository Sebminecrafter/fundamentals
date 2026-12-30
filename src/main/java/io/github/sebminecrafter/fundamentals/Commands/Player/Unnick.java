package io.github.sebminecrafter.fundamentals.Commands.Player;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import static io.github.sebminecrafter.fundamentals.Main.*;

/// `/unnick` command removes a player's nickname
public class Unnick implements FundamentalCommand {
    /// Creates a new instance of the `/unnick` command
    public Unnick() {
    }

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        Player player;
        if (args.length == 0 && (sender instanceof Player p)) {
            player = p;
        } else if (args.length == 1) {
            if (!sender.hasPermission("fundamentals.staff.nick-other")) {
                Commands.safeSend(sender, lang.getKey("msgs.noperms"));
                return true;
            }
            player = Bukkit.getPlayerExact(args[0]);
        } else {
            return false;
        }
        if (player == null) {
            Commands.safeSend(sender, lang.getKey("msgs.offline"));
            return true;
        }

        PlaceholderHelper helper = new PlaceholderHelper();
        helper.addLiteral("player", player.getName());

        playerDataStore.get(player.getUniqueId()).setNickname(null);
        Nick.updateNickname(player);

        Commands.safeSend(player, lang.getKey("cmds.unnick.player", helper));
        logger.log(lang.getKey("cmds.unnick.log", helper));

        return true;
    }
}
