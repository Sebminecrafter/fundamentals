package io.github.sebminecrafter.fundamentals.Commands.Player;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.Statistic;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.Optional;

import static io.github.sebminecrafter.fundamentals.Main.lang;
import static io.github.sebminecrafter.fundamentals.Main.offlinePlayerCache;

/// Handles the Fundamentals `/playtime` command.
public class Playtime implements FundamentalCommand {

    /// Creates a new `/playtime` command handler.
    public Playtime() {
    }

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        if (args.length == 0 && sender instanceof Player player) {
            PlaceholderHelper helper = getHelperForTicks(player.getStatistic(Statistic.PLAY_ONE_MINUTE));
            helper.add("player", player.getName());

            Commands.safeSend(player, lang.getKey("cmds.playtime.self", helper.getReplace()));

            return true;
        } else if (args.length == 1) {
            Optional<OfflinePlayer> target = offlinePlayerCache.getOfflinePlayer(args[0]);

            if (target.isEmpty()) {
                PlaceholderHelper tempHelper = new PlaceholderHelper();
                tempHelper.addLiteral("player", args[0]);
                Commands.safeSend(sender, lang.getKey("msgs.playernotfound", tempHelper));
                return true;
            }

            OfflinePlayer player = target.get();

            PlaceholderHelper helper = getHelperForTicks(target.get().getStatistic(Statistic.PLAY_ONE_MINUTE));
            helper.add("player", player.getName());
            helper.add("playtime", playtime(helper));

            Commands.safeSend(sender, lang.getKey("cmds.playtime.other", helper.getReplace()));

            return true;
        }
        return false;
    }

    /// Converts playtime ticks into the placeholders used by the command messages.
    /// @param ticks the player's playtime in server ticks
    /// @return a helper containing component and total duration values
    private static PlaceholderHelper getHelperForTicks(long ticks) {
        long seconds = ticks / (long) Bukkit.getServerTickManager().getTickRate();
        PlaceholderHelper helper = new PlaceholderHelper();
        Duration duration = Duration.ofSeconds(seconds);

        helper.add("seconds", Integer.toString(duration.toSecondsPart()));
        helper.add("minutes", Integer.toString(duration.toMinutesPart()));
        helper.add("hours", Integer.toString(duration.toHoursPart()));
        helper.add("days", Long.toString(duration.toDaysPart()));

        helper.add("total-seconds", Long.toString(duration.toSeconds()));
        helper.add("total-minutes", Long.toString(duration.toMinutes()));
        helper.add("total-hours", Long.toString(duration.toHours()));

        return helper;
    }

    /// Gets the playtime of a player and formats it based on the placeholder format in lang.yml
    /// @param player The player to get the playtime of
    /// @return The playtime formatted as specified in lang.yml
    public static String playtime(Player player) {
        return playtime(player.getStatistic(Statistic.PLAY_ONE_MINUTE));
    }

    /// Gets the playtime of a player based on `ticks` using the placeholder format in lang.yml
    /// @param ticks the player's playtime in server ticks
    /// @return The playtime formatted as specified in lang.yml
    private static String playtime(long ticks) {
        PlaceholderHelper helper = getHelperForTicks(ticks);
        return playtime(helper);
    }

    /// Gets the playtime of a player based on placeholders using the placeholder format in lang.yml
    /// @param helper the [PlaceholderHelper] with `seconds`, `minutes`, `hours`, `days`, `total-seconds`, `total-minutes`, and `total-hours`
    /// @return The playtime formatted as specified in lang.yml
    private static String playtime(PlaceholderHelper helper) {
        return lang.getKey("cmds.playtime.placeholder", helper.getReplace());
    }
}
