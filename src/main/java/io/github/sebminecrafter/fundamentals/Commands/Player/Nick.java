package io.github.sebminecrafter.fundamentals.Commands.Player;

import io.github.sebminecrafter.fundamentals.Chat.ChatFilter;
import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.FundamentalCommand;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import io.github.sebminecrafter.fundamentals.IO.PlayerData.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;

import java.util.Collections;
import java.util.List;
import java.util.logging.Level;

import static io.github.sebminecrafter.fundamentals.Main.*;

/// `/nick` command sets a player's nickname
public class Nick implements FundamentalCommand, Listener {
    /// The filters
    private final ChatFilter filters;

    /// Creates a new instance of the `/nick` command
    /// @param plugin The main plugin instance
    public Nick(Plugin plugin) {
        filters = ChatFilter.compile(config.getStringMap("enabled.chat.filters"), (filterName, error) ->
                logger.log(Level.SEVERE, "Invalid chat filter '" + filterName + "' in enabled.chat.filters, skipping it: " + error));
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @Override
    public boolean execute(CommandSender sender, String[] args, String label) {
        Player player;
        if (args.length == 1 && (sender instanceof Player p)) {
            player = p;
        } else if (args.length == 2) {
            if (!sender.hasPermission("fundamentals.staff.nick-other")) {
                Commands.safeSend(sender, lang.getKey("msgs.noperms"));
                return true;
            }
            player = Bukkit.getPlayerExact(args[1]);
        } else {
            return false;
        }
        if (player == null) {
            Commands.safeSend(sender, lang.getKey("msgs.offline"));
            return true;
        }

        String nickname = args[0].replaceAll("[^a-zA-Z_]", "_");

        if (notAllowed(nickname) || nickname.isBlank()) {
            Commands.safeSend(sender, lang.getKey("cmds.nick.not-allowed"));
            return true;
        }

        PlaceholderHelper helper = new PlaceholderHelper();
        helper.addLiteral("player", player.getName());
        helper.addLiteral("nickname", nickname);

        playerDataStore.get(player.getUniqueId()).setNickname(nickname);
        updateNickname(player);

        Commands.safeSend(player, lang.getKey("cmds.nick.player", helper));
        logger.log(lang.getKey("cmds.nick.log", helper));

        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length < 3) {
            return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
        }
        return Collections.emptyList();
    }

    /// Sets a player's display name to their nickname on join
    /// @param event The [PlayerJoinEvent]
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        updateNickname(event.getPlayer());
    }

    /// Updates a player's nickname based on their [PlayerData]
    /// @param player The player to update the nickname of
    public static void updateNickname(Player player) {
        PlayerData data = playerDataStore.get(player.getUniqueId());
        String nickname = data.getNickname();

        String name = nickname;
        if (name != null) {
            name = nickname.replaceAll("[^a-zA-Z_]", "_");
            if (name.isBlank()) name = null;
            if (name != null) {
                name = config.getString("nick.prefix") + name;
            }
        }

        if (config.getBoolean("nick.display")) player.setDisplayName(name);
        if (config.getBoolean("nick.tab-list")) player.setPlayerListName(name);
        player.setCustomName(name);
    }

    /// Checks if a nickname violates the text filters
    /// @param name The nickname to check
    /// @return Whether it violates the filters
    private boolean notAllowed(String name) {
        return filters.firstMatch(name) != null
                || filters.firstMatch(name.replace('_', ' ')) != null;
    }
}
