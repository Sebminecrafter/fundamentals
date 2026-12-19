package io.github.sebminecrafter.fundamentals.Commands.Staff;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static io.github.sebminecrafter.fundamentals.Main.lang;
import static io.github.sebminecrafter.fundamentals.Main.logger;

/// Handles the Fundamentals `/gamemode` command.
public class GamemodeSimplifier implements FundamentalCommand {
    /// Creates a new `/gamemode` command handler.
    public GamemodeSimplifier() {}

    /*
     * WARNING
     * ABSOLUTE SPAGHETTI CODE AHEAD
     */

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        if (args.length > 2) {
            return false;
        }
        String name = label.toLowerCase();
        GameMode gamemode;
        Player player;
        switch (name) {
            case "gms" -> gamemode = GameMode.SURVIVAL;
            case "gmc" -> gamemode = GameMode.CREATIVE;
            case "gma" -> gamemode = GameMode.ADVENTURE;
            case "gmsp" -> gamemode = GameMode.SPECTATOR;
            default -> {
                if (args.length == 0) {
                    return false;
                } else if (args.length == 1) {
                    gamemode = switchGm(args[0]);
                } else {
                    gamemode = switchGm(args[1]);
                }
            }
        }
        // Check valid gamemode
        if (gamemode == null) {
            Commands.safeSend(sender, lang.getKey("msgs.invalid"));
            return true;
        }

        if (name.equals("gm") || name.equals("gamemode")) {
            if (args.length > 1) {
                player = Bukkit.getPlayerExact(args[0]);
            } else {
                if (!(sender instanceof Player)) {
                    Commands.safeSend(sender, lang.getKey("msgs.playeronly"));
                    return true;
                }
                player = (Player) sender;
            }
        } else {
            if (args.length > 1) {
                return false;
            } else if (args.length == 1) {
                player = Bukkit.getPlayerExact(args[0]);
            } else {
                if (!(sender instanceof Player)) {
                    Commands.safeSend(sender, lang.getKey("msgs.playeronly"));
                    return true;
                }
                player = (Player) sender;
            }
        }
        if (player == null) {
            Commands.safeSend(sender, lang.getKey("msgs.offline"));
            return true;
        }
        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("player", sender.getName());
        helper.add("victim", player.getName());
        helper.add("gm", gamemode.name());
        player.setGameMode(gamemode);
        Commands.safeSend(player, lang.getKey("staffcmds.gamemode.staff", helper.getReplace()));
        logger.log(lang.getKey("staffcmds.gamemode.log", helper.getReplace()));
        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        List<String> list = new ArrayList<>();
        if (args.length < 2) {
            Player[] onlinePlayers = Bukkit.getOnlinePlayers().toArray(new Player[0]);
            for (Player player : onlinePlayers) {
                list.add(player.getName());
            }
        } else if (args.length < 3) {
            list = List.of(
                    "adventure",
                    "creative",
                    "survival",
                    "spectator",
                    "a", "c", "s", "sp"
            );
        } else {
            list = List.of(args[args.length-1]);
        }
        return list;
    }

    /// Takes an alias for a gamemode and gets the
    /// @param string The alias for the command (e.g. "s")
    /// @return The {@link GameMode} for the given alias (e.g. `GameMode.SURVIVAL`)
    ///
    private GameMode switchGm(String string) {
        GameMode gamemode;
        switch (string.toLowerCase(Locale.ROOT)) {
            case "c", "creative" -> gamemode = GameMode.CREATIVE;
            case "s", "survival" -> gamemode = GameMode.SURVIVAL;
            case "a", "adventure" -> gamemode = GameMode.ADVENTURE;
            case "sp", "spectator" -> gamemode = GameMode.SPECTATOR;
            default -> gamemode = null;
        }
        return gamemode;
    }

}
