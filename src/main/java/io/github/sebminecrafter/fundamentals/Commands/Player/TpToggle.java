package io.github.sebminecrafter.fundamentals.Commands.Player;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.PlayerData.PlayerData;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;

import static io.github.sebminecrafter.fundamentals.Main.lang;
import static io.github.sebminecrafter.fundamentals.Main.playerDataStore;

public class TpToggle implements FundamentalCommand {
    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        if (!(sender instanceof Player player)) {
            Commands.safeSend(sender, lang.getKey("msgs.playeronly"));
            return true;
        }
        if (args.length != 0) return false;
        PlayerData data = playerDataStore.get(player.getUniqueId());
        boolean previousStatus = data.getTpToggle();
        data.setTpToggle(!previousStatus);
        if (previousStatus) {
            // Was enabled, now disabled
            Commands.safeSend(player, lang.getKey("cmds.tptoggle.disable"));
        } else {
            // Was disabled, now enabled
            Commands.safeSend(player, lang.getKey("cmds.tptoggle.enable"));
        }
        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        return List.of();
    }
}
