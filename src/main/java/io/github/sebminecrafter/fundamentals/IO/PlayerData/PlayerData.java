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
    // Last known name+ip
    /** The last known username of the player */
    private String lastName = "UNKNOWN";
    /** The last known IP of the player */
    private String lastIP = "UNKNOWN";
    // Toggles
    /** Whether the player currently has tp auto enabled */
    private Boolean tpAuto = false;
    /** Whether the player currently has teleport requests enabled */
    private Boolean tpToggle = true;
    /** Whether the player currently has private messages enabled */
    private Boolean msgToggle = true;
    /** Players that are currently being ignored */
    private Set<UUID> ignored = new LinkedHashSet<>();

    // Code below

    /** @return the last known IP that this player joined from, as a {@link String} */
    public String getIP() {
        return lastIP;
    }

    /** @return the last known name of this player */
    public String getName() {
        return lastName;
    }

    /** Updates the last used name and ip of the player */
    public synchronized void update(Player player) {
        lastName = player.getName();
        InetSocketAddress address = player.getAddress();
        if (address != null) lastIP = address.getAddress().getHostAddress();
    }

    // Toggles
    /** Enable/disable tp auto */
    public synchronized void setTpAuto(boolean value) {
        tpAuto = value;
    }
    /** Enable/disable teleport requests */
    public synchronized void setTpToggle(boolean value) {
        tpToggle = value;
    }
    /** Enable/disable private messages */
    public synchronized void setMsgToggle(boolean value) {
        msgToggle = value;
    }

    /** @return Whether the player currently has tp auto enabled */
    public synchronized boolean getTpAuto() {
        return tpAuto != null && tpAuto;
    }
    /** @return Whether the player currently has teleport requests enabled */
    public synchronized boolean getTpToggle() {
        return tpToggle != null && tpToggle;
    }
    /** @return Whether the player currently has private messages enabled */
    public synchronized boolean getMsgToggle() {
        return msgToggle != null && msgToggle;
    }

    // Stuff related to ignoring players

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

    /** Get a lock on the object and supply it to {@code action} */
    synchronized <T> T locked(java.util.function.Supplier<T> action) {
        return action.get();
    }

    /**
     * Get an offline player, if their profile exists.
     * @return an {@link Optional} of an {@link OfflinePlayer} or an empty {@link Optional}
     */
    public static Optional<OfflinePlayer> getOfflinePlayer(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) return Optional.of(online);

        return Arrays.stream(Bukkit.getOfflinePlayers())
                .filter(player -> player.getName() != null)
                .filter(player -> player.getName().equalsIgnoreCase(name))
                .findFirst();
    }
}
