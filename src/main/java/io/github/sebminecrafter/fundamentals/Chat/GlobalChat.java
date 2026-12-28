package io.github.sebminecrafter.fundamentals.Chat;

import io.github.sebminecrafter.fundamentals.Commands.Commands;
import io.github.sebminecrafter.fundamentals.Commands.Player.Ignore;
import io.github.sebminecrafter.fundamentals.IO.PlaceholderHelper;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.logging.Level;
import java.util.regex.Pattern;

import static io.github.sebminecrafter.fundamentals.Main.*;

/// Handles chat messages and filtering
public class GlobalChat implements Listener {
    /// The [Ignore] instance
    private final Ignore ignore;
    /// The regex [Pattern] for detecting URLs
    private final Pattern urlRegex;
    /// Compiled from the config, replaced when the config is reloaded.
    private volatile ChatFilter filters;

    /// Creates and registers listeners for a new `GlobalChat` instance
    /// @param plugin The main plugin instance to register listeners to
    /// @param ignore The [Ignore] instance
    public GlobalChat(Plugin plugin, Ignore ignore) {
        this.ignore = ignore;

        this.urlRegex = Pattern.compile(
                "\\b(?:(?:https?|ftp)://|www\\.)?(?:[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?\\.)+[a-zA-Z]{2,63}(?::\\d{1,5})?(?:/\\S*)?\\b",
                Pattern.CASE_INSENSITIVE+Pattern.UNICODE_CASE);

        this.filters = compileFilters();

        Bukkit.getPluginManager().registerEvents(this, plugin);
        if (config.isEnabled("chat.customjl")) {
            new JoinsAndLeaves(plugin);
        }
        if (config.isEnabled("chat.customdeaths")) {
            new DeathMessage(plugin);
        }
    }

    /// Handles chat events
    /// @param event The [AsyncPlayerChatEvent]
    @EventHandler(priority = EventPriority.NORMAL)
    public void onChat(AsyncPlayerChatEvent event) {
        if (!config.isEnabled("chat.globalchat")) return;

        Player player = event.getPlayer();
        String message = event.getMessage();
        if (message.startsWith("/")) return;

        event.setCancelled(true);
        if (notAllowed(message, player)) return;

        PlaceholderHelper helper = new PlaceholderHelper();
        helper.add("player", player.getDisplayName());

        String formattedMessage = lang.getKey("chat.format", helper.getReplace(),
                Map.of("msg", formatPlayerText(player, message)));
        logger.log(formattedMessage);
        for (Player p : new ArrayList<>(event.getRecipients())) {
            if (ignore.isIgnoring(p.getUniqueId(), player.getUniqueId())) continue;
            Commands.safeSend(p, formattedMessage);
        }
    }

    /// Formats a player message based on config
    /// @param player The player who sent the message
    /// @param message The message text
    /// @return The formatted message, as a [String]
    public String formatPlayerText(Player player, String message) {
        String text;
        if (canUseColors(player)) {
            text = lang.formatColors(message);
        } else {
            text = message.replace("§", "");
        }
        return text.replace("\n", "").replace("\r", "");
    }

    /// Applies changes to the chat filter in the config.
    public void reload() {
        this.filters = compileFilters();
    }

    /// Compiles the filters for chat
    /// @return The compiled filters [ChatFilter] instance
    private ChatFilter compileFilters() {
        // An empty section means no filters
        return ChatFilter.compile(config.getStringMap("enabled.chat.filters"), (name, error) ->
                logger.log(Level.SEVERE, "Invalid chat filter '" + name + "' in enabled.chat.filters, skipping it: "
                        + error));
    }

    /// Checks if a player is allowed to use colors
    /// @param player The player to check
    /// @return whether the given player is allowed to use colors in chat
    private boolean canUseColors(Player player) {
        // Colors allowed at all?
        if (!config.isEnabled("chat.colors")) return false;
        // Need a perm for it?
        if (!config.isEnabled("chat.needpermforcolors")) return true;
        // Do they have the perm or not?
        return player.hasPermission("fundamentals.player.chat.colors");
    }

    /// Checks if a message is not allowed
    /// @param message The message to check
    /// @param player The player to message if the message is not allowed
    /// @return whether the message is not allowed to be sent
    ///         (`true` - don't send, `false` - do send)
    public boolean notAllowed(String message, Player player) {
        if (playerDataStore.get(player.getUniqueId()).isMuted()) {
            Commands.safeSend(player, lang.getKey("msgs.muted"));
            return true;
        }

        Matcher matcher;

        matcher = urlRegex.matcher(message);
        if (matcher.find() && !config.isEnabled("chat.allowlinks")) {
            Commands.safeSend(player, lang.getKey("chat.nolinks"));
            return true;
        }

        if (filters.firstMatch(message) != null) {
            Commands.safeSend(player, lang.getKey("chat.disallowed"));
            return true;
        }

        return false;
    }
}
