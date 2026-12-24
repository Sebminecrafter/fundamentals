package io.github.sebminecrafter.fundamentals.IO.PlayerData;

import org.bukkit.entity.Player;

import java.net.InetSocketAddress;
import java.util.*;

/// Stores a player's last known identity and persistent command preferences,
/// along with other data and toggles.
public final class PlayerData {
    // Last known name+ip
    /// The last known username of the player
    private String lastName = "UNKNOWN";
    /// The last known IP of the player
    private String lastIP = "UNKNOWN";
    /// Current nickname of player
    private String nickname = null;
    // Toggles
    /// Whether the player currently has tp auto enabled
    private Boolean tpAuto = false;
    /// Whether the player currently has teleport requests enabled
    private Boolean tpToggle = true;
    /// Whether the player currently has private messages enabled
    private Boolean msgToggle = true;
    /// Players that are currently being ignored
    private Set<UUID> ignored = new LinkedHashSet<>();
    /// Whether the player is currently muted
    private Boolean isMuted = false;

    // Code below

    /// Creates a player data record with default values.
    public PlayerData() {
    }

    /// Gets the last known IP address for the player.
    /// @return the last known IP that this player joined from, as a [String]
    public String getIP() {
        return lastIP;
    }

    /// Gets the last known username for the player.
    /// @return the last known name of this player
    public String getName() {
        return lastName;
    }

    /// Updates the last known name and IP address from an online player.
    /// @param player the player whose identity should be recorded
    public synchronized void update(Player player) {
        lastName = player.getName();
        InetSocketAddress address = player.getAddress();
        if (address != null)
            lastIP = address.getAddress().getHostAddress();
    }

    /// Sets the player's nickname
    /// @param name the new nickname to set
    public synchronized void setNickname(String name) {
        nickname = name;
    }

    // Toggles
    /// Enables or disables automatic teleport acceptance.
    /// @param value {@code true} to enable automatic acceptance
    public synchronized void setTpAuto(boolean value) {
        tpAuto = value;
    }

    /// Enables or disables incoming teleport requests.
    /// @param value {@code true} to allow teleport requests
    public synchronized void setTpToggle(boolean value) {
        tpToggle = value;
    }

    /// Enables or disables incoming private messages.
    /// @param value {@code true} to allow private messages
    public synchronized void setMsgToggle(boolean value) {
        msgToggle = value;
    }

    /// Sets whether the player is muted.
    /// @param muted {@code true} to mark the player as muted
    public synchronized void setMuted(boolean muted) {
        isMuted = muted;
    }

    /// Checks whether automatic teleport acceptance is enabled.
    /// @return whether the player currently has tp auto enabled
    public synchronized boolean getTpAuto() {
        return tpAuto != null && tpAuto;
    }

    /// Checks whether incoming teleport requests are enabled.
    /// @return whether the player currently has teleport requests enabled
    public synchronized boolean getTpToggle() {
        return tpToggle != null && tpToggle;
    }

    /// Checks whether incoming private messages are enabled.
    /// @return whether the player currently has private messages enabled
    public synchronized boolean getMsgToggle() {
        return msgToggle != null && msgToggle;
    }

    /// Checks whether the player is muted.
    /// @return whether the player is currently muted
    public synchronized boolean isMuted() {
        return isMuted != null && isMuted;
    }

    /// Gets the current nickname for the player
    /// @return the current nickname, or null if no nickname
    public synchronized String getNickname() {
        return nickname;
    }

    // Stuff related to ignoring players

    /// Checks whether this player ignores another player.
    /// @param other the UUID of the player to check
    /// @return {@code true} if the player is ignoring {@code other}
    public synchronized boolean isIgnoring(UUID other) {
        return ignored != null && ignored.contains(other);
    }

    /// Adds another player to this player's ignore list.
    /// @param other the UUID of the player to ignore
    public synchronized void ignore(UUID other) {
        if (ignored == null) {
            ignored = new LinkedHashSet<>();
        }
        ignored.add(other);
    }

    /// Removes another player from this player's ignore list.
    /// @param other the UUID of the player to stop ignoring
    public synchronized void unignore(UUID other) {
        if (ignored != null) {
            ignored.remove(other);
        }
    }

    // other code

    /// Runs an operation while holding this object's monitor.
    /// @param <T>    the operation's result type
    /// @param action the operation to run
    /// @return the operation's result
    synchronized <T> T locked(java.util.function.Supplier<T> action) {
        return action.get();
    }
}
