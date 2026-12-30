package io.github.sebminecrafter.fundamentals.IO;

import io.github.sebminecrafter.fundamentals.Commands.Player.Playtime;
import io.github.sebminecrafter.fundamentals.Main;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import static io.github.sebminecrafter.fundamentals.Main.playerDataStore;

/// The Fundamentals PlaceholderAPI expansion
public class PapiExpansion extends PlaceholderExpansion {
    /// The main plugin instance
    private final Main plugin;

    /// Creates a new PlaceholderAPI expansion instance
    /// @param main The plugin instance
    public PapiExpansion(Main main) {
        plugin = main;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "fundamentals";
    }

    @Override
    public @NotNull String getAuthor() {
        return String.join(", ", plugin.getDescription().getAuthors());
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public boolean canRegister() {
        return true;
    }

    @Override
    public @Nullable String onPlaceholderRequest(Player player, @NotNull String params) {
        return switch (params.toLowerCase()) {
            case "version" -> getVersion();
            case "nickname" -> {
                if (player == null) yield null;
                String name = playerDataStore.get(player.getUniqueId()).getNickname();
                if (name == null) yield player.getName();
                yield name;
            }
            case "playtime" -> {
                if (player == null) yield null;
                yield Playtime.playtime(player);
            }
            default -> null;
        };
    }
}
