package io.github.sebminecrafter.fundamentals.Commands.Player;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;

import static io.github.sebminecrafter.fundamentals.Main.lang;

/// `/igt` command tells player the current in-game time
public class Igt implements FundamentalCommand {
    /// Creates a new instance of the `/igt` command
    public Igt() {
    }

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        if (args.length != 0) return false;

        World world;
        if (sender instanceof Player p) {
            world = p.getWorld();
        } else {
            world = Bukkit.getWorlds().getFirst();
        }

        long ticks = world.getTime();
        long adjustedTicks = (ticks + 6000) % 24000;

        int t_hours = (int) (adjustedTicks / 1000);
        int minutes = (int) ((adjustedTicks % 1000) * 60 / 1000);

        int hours = t_hours % 12;
        if (hours == 0) hours = 12;

        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("ticks", String.valueOf(ticks));
        helper.add("hours", String.valueOf(hours));
        helper.add("24hours", String.valueOf(t_hours));
        helper.add("minutes", String.format("%02d", minutes));
        helper.add("ampm", (t_hours >= 12 ? "PM" : "AM"));

        Commands.safeSend(sender, lang.getKey("cmds.igt", helper));

        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        return List.of();
    }
}
