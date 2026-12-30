package io.github.sebminecrafter.fundamentals.Commands.Player;

import io.github.sebminecrafter.fundamentals.Chat.GlobalChat;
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

import static io.github.sebminecrafter.fundamentals.Main.*;

/// `/nick` command sets a player's nickname
public class Nick implements FundamentalCommand, Listener {
    /// The chat instance for filtering nicknames
    private final GlobalChat chat;

    /// Creates a new instance of the `/nick` command
    /// @param plugin The main plugin instance
    /// @param globalChat the [GlobalChat] instance for filtering
    public Nick(Plugin plugin, GlobalChat globalChat) {
        Bukkit.getPluginManager().registerEvents(this, plugin);
        this.chat = globalChat;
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

        if (chat.notAllowed(nickname, player) || nickname.isBlank()) {
            return true;
        }

        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("player", player.getName());
        helper.add("nickname", nickname);

        playerDataStore.get(player.getUniqueId()).setNickname(nickname);
        updateNickname(player);

        Commands.safeSend(player, lang.getKey("cmds.nick.player", helper.getReplace()));
        logger.log(lang.getKey("cmds.nick.log", helper.getReplace()));

        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length == 1) {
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

        String name = nickname.replaceAll("[^a-zA-Z_]", "_");
        if (name.isBlank()) name = null;
        if (name != null) name += config.getString("nick.prefix");

        if (config.getBoolean("nick.display")) player.setDisplayName(name);
        if (config.getBoolean("nick.tab-list")) player.setPlayerListName(name);
        player.setCustomName(name);
    }
}
