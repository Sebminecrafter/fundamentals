package io.github.sebminecrafter.fundamentals.Commands;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.stream.Collectors;

/// Represents a runnable command for Fundamentals.
///
/// A {@link FundamentalCommand} supports executing and tab completing:
///
/// - `execute(sender, args, label)` executes the command.
/// - `tabComplete(sender, args)` tab-completes the command.
///
public interface FundamentalCommand {
    /// Executes the command for the given sender, args, and label.
    ///
    /// @param sender The sender of the command (e.g. a {@link Player})
    /// @param args   The arguments for the command (e.g. `["help"]`)
    /// @param label  The label for the command (e.g. `gamemode`)
    /// @return whether to show the usage message or not / whether the command was
    ///        used correctly
    ///
    default boolean execute(CommandSender sender, String[] args, String label) {
        Commands.safeSend(sender, "Not implemented yet!");
        return true;
    }

    /// Tab-completes the command for the given sender and args.
    ///
    /// @param sender The sender for the tab complete (e.g. a {@link Player})
    /// @param args   The current arguments to be tab-completed (e.g
    ///              `["apple", "64"]`)
    /// @return a {@link List} of strings for the tab-complete
    ///
    default List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length < 2) {
            String args0 = "";
            if (args.length == 1) {
                args0 = args[0];
            }
            return Bukkit.matchPlayer(args0).stream()
                    .map(Player::getName)
                    .collect(Collectors.toList());
        } else {
            return List.of(args[args.length - 1]);
        }
    }
}
