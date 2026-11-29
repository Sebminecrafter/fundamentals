package io.github.sebminecrafter.fundamentals.IO.PlayerData;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.net.InetSocketAddress;
import java.util.*;

/**
 * Different player-specific stored data
 */
public final class PlayerData {
    private String lastName;
    private String lastIP;

    /** @return the last known IP that this player joined from, as a {@link String} */
    public String getIP() {
        return lastIP;
    }

    /** @return the last known name of this player */
    public String getName() {
        return lastName;
    }

    /** Updates the last used name and ip of the player */
    public void update(Player player) {
        lastName = player.getName();
        InetSocketAddress address = player.getAddress();
        if (address != null) lastIP = address.getAddress().getHostAddress();
    }

    // Stuff related to ignoring players
    /** Players that are currently being ignored */
    private Set<UUID> ignored = new LinkedHashSet<>();

    /** @return true if player {@code other} is being ignored */
    public synchronized boolean isIgnoring(UUID other) {
        return ignored != null && ignored.contains(other);
    }

    /** Ignore player {@code other} */
    public synchronized void ignore(UUID other) {
        if (ignored == null) {
            ignored = new LinkedHashSet<>();
        }
        ignored.add(other);
    }

    /** Stop ignoring player {@code other} */
    public synchronized void unignore(UUID other) {
        if (ignored != null) {
            ignored.remove(other);
        }
    }

    // other code

    synchronized <T> T locked(java.util.function.Supplier<T> action) {
        return action.get();
    }

    public static Optional<OfflinePlayer> getOfflinePlayer(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) return Optional.of(online);

        return Arrays.stream(Bukkit.getOfflinePlayers())
                .filter(player -> player.getName() != null)
                .filter(player -> player.getName().equalsIgnoreCase(name))
                .findFirst();
    }
}
