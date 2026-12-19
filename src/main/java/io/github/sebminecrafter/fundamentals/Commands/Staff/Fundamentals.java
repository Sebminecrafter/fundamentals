package io.github.sebminecrafter.fundamentals.Commands.Staff;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.Commands.Player.Info;
import io.github.sebminecrafter.fundamentals.Commands.Player.Rules;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.help.HelpTopic;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static io.github.sebminecrafter.fundamentals.Main.*;

///  Handles the Fundamentals {@code /fundamentals} command. 
public class Fundamentals implements FundamentalCommand {

    ///  Creates a new {@code /fundamentals} command handler. 
    public Fundamentals() {}

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        if (args.length == 0) {
            return false;
        }
        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("player", sender.getName());
        switch (args[0].toLowerCase()) {
            case "reloadconfig" -> {
                if (args.length != 1) {
                    return false;
                }
                config.loadConfig();
                lang.loadConfig();
                chat.reload();
                ((Rules) commands.getCommand("rules")).reload();
                ((Info) commands.getCommand("info")).reload();
                logger.log(lang.getKey("staffcmds.fundamentals.reloadconfig.log", helper.getReplace()));
                Commands.safeSend(sender, lang.getKey("staffcmds.fundamentals.reloadconfig.staff", helper.getReplace()));
                Commands.safeSend(sender, lang.getKey("staffcmds.fundamentals.reloadconfig.notice", helper.getReplace()));

                return true;
            }
            case "enablecommand" -> {
                if (args.length != 2) {
                    return false;
                }
                ConfigurationSection cmdsSection = config.getConfigurationSection("enabled.cmds");
                if (cmdsSection == null) {
                    Commands.safeSend(sender, lang.getKey("msgs.readerror"));
                    return true;
                }
                String command = args[1].toLowerCase();
                helper.add("command", command);
                if (!cmdsSection.contains(command)) {
                    Commands.safeSend(sender, lang.getKey("msgs.notfound"));
                    return true;
                }
                if (config.isEnabled("cmds." + command)) {
                    Commands.safeSend(sender, lang.getKey("staffcmds.fundamentals.enablecommand.state", helper.getReplace()));
                    return true;
                }
                config.setEnabled("cmds."+command, true);
                logger.log(lang.getKey("staffcmds.fundamentals.enablecommand.log", helper.getReplace()));
                Commands.safeSend(sender, lang.getKey("staffcmds.fundamentals.enablecommand.staff", helper.getReplace()));
                return true;
            }
            case "disablecommand" -> {
                if (args.length != 2) {
                    return false;
                }
                ConfigurationSection cmdsSection = config.getConfigurationSection("enabled.cmds");
                if (cmdsSection == null) {
                    Commands.safeSend(sender, lang.getKey("msgs.readerror"));
                    return true;
                }
                String command = args[1].toLowerCase();
                helper.add("command", command);
                if (!cmdsSection.contains(command)) {
                    Commands.safeSend(sender, lang.getKey("msgs.notfound"));
                    return true;
                }
                if (!config.isEnabled("cmds." + command)) {
                    Commands.safeSend(sender, lang.getKey("staffcmds.fundamentals.disablecommand.state", helper.getReplace()));
                    return true;
                }
                config.setEnabled("cmds."+command, false);
                logger.log(lang.getKey("staffcmds.fundamentals.disablecommand.log", helper.getReplace()));
                Commands.safeSend(sender, lang.getKey("staffcmds.fundamentals.disablecommand.staff", helper.getReplace()));
                return true;
            }
            case "check" -> {
                updateChecker.check(sender);
                return true;
            }
            case "update" -> {
                updateChecker.update(sender);
                return true;
            }
            case "help" -> {
                if (args.length != 1) {
                    return false;
                }
                HelpTopic helpTopic = Bukkit.getHelpMap().getHelpTopic("Fundamentals");
                if (helpTopic == null) {
                    Commands.safeSend(sender, lang.getKey("msgs.readerror"));
                    return true;
                }
                String helpText = helpTopic.getFullText(sender);
                Commands.safeSend(sender, helpText);
                return true;
            }
        }
        return false;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length == 1) {
            String partial = args[0].toLowerCase();
            return Stream.of("reloadconfig", "enablecommand", "disablecommand", "help", "check", "update")
                    .filter(s -> s.startsWith(partial))
                    .collect(Collectors.toList());
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("enablecommand") || args[0].equalsIgnoreCase("disablecommand"))) {
            ConfigurationSection cmdsSection = config.getConfigurationSection("enabled.cmds");
            if (cmdsSection == null) return new ArrayList<>();
            String partial = args[1].toLowerCase();
            return cmdsSection.getKeys(false).stream()
                    .filter(s -> s.toLowerCase().startsWith(partial))
                    .collect(Collectors.toList());
        }
        return List.of();
    }
}
