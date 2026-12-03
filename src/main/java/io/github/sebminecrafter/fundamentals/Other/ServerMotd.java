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

public class ServerMotd implements Listener {
    private final FormattedCache defaultMotd = new FormattedCache();
    private final FormattedCache fullMotd = new FormattedCache();

    public ServerMotd(Plugin plugin) {
        Bukkit.getServer().getPluginManager().registerEvents(this, plugin);
    }

    /** Called from the network threads, for every server list ping. */
    @EventHandler
    public void onServerListPing(@NotNull ServerListPingEvent event) {
        String motd = null;
        if (event.getNumPlayers() >= event.getMaxPlayers()) {
            motd = fullMotd.get(config.getString("motd.full"));
        }
        if (motd == null || motd.isEmpty()) motd = defaultMotd.get(config.getString("motd.default"));

        // Nothing configured, leave the MOTD alone
        if (motd == null) return;
        event.setMotd(motd);
    }

    /** Formats a config value once, and again only when the value changes (like after a reload). */
    private static final class FormattedCache {
        private record Entry(String raw, String formatted) {
        }

        private volatile Entry entry;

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
