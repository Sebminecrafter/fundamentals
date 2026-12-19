package io.github.sebminecrafter.fundamentals.Other;

import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerListPingEvent;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

import static io.github.sebminecrafter.fundamentals.Main.config;
import static io.github.sebminecrafter.fundamentals.Main.lang;

/// Applies the configured message of the day to server-list ping responses.
public class ServerMotd implements Listener {
    /// Cached formatted fallback MOTD.
    private final FormattedCache defaultMotd = new FormattedCache();
    /// Cached formatted MOTD shown when the server is full.
    private final FormattedCache fullMotd = new FormattedCache();

    /// Creates the listener and registers it with the server.
    ///
    /// @param plugin the plugin instance
    public ServerMotd(Plugin plugin) {
        Bukkit.getServer().getPluginManager().registerEvents(this, plugin);
    }

    /// Called from the network threads, for every server list ping.
    ///
    /// @param event the ping event to update
    @EventHandler
    public void onServerListPing(@NotNull ServerListPingEvent event) {
        String motd = null;
        if (event.getNumPlayers() >= event.getMaxPlayers()) {
            motd = fullMotd.get(config.getString("motd.full"));
        }
        if (motd == null || motd.isEmpty())
            motd = defaultMotd.get(config.getString("motd.default"));

        // Nothing configured, leave the MOTD alone
        if (motd == null)
            return;
        event.setMotd(motd);
    }

    /// Formats a config value once, and again only when the value changes (like
    /// after a reload).
    private static final class FormattedCache {
        /// Raw and formatted forms of a cached MOTD value.
        ///
        /// @param raw       the unformatted configuration value
        /// @param formatted the formatted MOTD
        private record Entry(String raw, String formatted) {
        }

        /// The currently cached value, if one has been formatted.
        private volatile Entry entry;

        /// Creates an empty formatting cache.
        private FormattedCache() {
        }

        /// Gets the formatted value, refreshing it when the raw value changes.
        ///
        /// @param raw the unformatted configuration value
        /// @return the formatted value, or {@code null} when the input is {@code null}
        String get(String raw) {
            Entry current = entry;
            if (current == null || !Objects.equals(current.raw(), raw)) {
                current = new Entry(raw, lang.formatColors(raw));
                entry = current;
            }
            return current.formatted();
        }
    }
}
