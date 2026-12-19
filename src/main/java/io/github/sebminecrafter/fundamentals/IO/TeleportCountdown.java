package io.github.sebminecrafter.fundamentals.IO;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.function.Consumer;

/// Wrap for {@link Countdown} to run a movement/damage-check countdown
/// to teleport a player to (world, x, y, z, yaw, pitch)
///
@SuppressWarnings("unused")
public class TeleportCountdown {

    /// Player who will be teleported when the countdown completes.
    private final Player player;
    /// Destination copied when the countdown is created.
    private final Location destination;
    /// Countdown implementation used to schedule the teleport.
    private final Countdown countdown;

    /// Whether movement cancels the countdown.
    private boolean cancelOnMove = true;
    /// Whether damage cancels the countdown.
    private boolean cancelOnDamage = true;
    /// Squared movement distance that triggers cancellation.
    private double moveThresholdSquared = 0.01;

    /// Player location when the countdown starts.
    private Location startLocation;
    /// Highest health observed since the countdown started.
    private double startHealth;

    /// Creates a teleport countdown for a named world destination.
    ///
    /// @param player    the player to teleport
    /// @param worldName the destination world's name
    /// @param x         the destination X coordinate
    /// @param y         the destination Y coordinate
    /// @param z         the destination Z coordinate
    /// @param yaw       the destination yaw
    /// @param pitch     the destination pitch
    /// @param seconds   the countdown duration in seconds
    /// @throws IllegalArgumentException if the named world is not loaded
    public TeleportCountdown(Player player, String worldName, double x, double y, double z,
            float yaw, float pitch, int seconds) {
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            throw new IllegalArgumentException("World not found: " + worldName);
        }
        this.player = player;
        this.destination = new Location(world, x, y, z, yaw, pitch);
        this.countdown = new Countdown(seconds);
    }

    /// Creates a teleport countdown for a location.
    ///
    /// @param player      the player to teleport
    /// @param destination the destination location
    /// @param seconds     the countdown duration in seconds
    public TeleportCountdown(Player player, Location destination, int seconds) {
        this.player = player;
        this.destination = destination.clone();
        this.countdown = new Countdown(seconds);
    }

    /// Sets whether movement cancels the countdown.
    ///
    /// @param cancelOnMove {@code true} to cancel when the player moves
    /// @return this countdown
    public TeleportCountdown cancelOnMove(boolean cancelOnMove) {
        this.cancelOnMove = cancelOnMove;
        return this;
    }

    /// Sets whether damage cancels the countdown.
    ///
    /// @param cancelOnDamage {@code true} to cancel when the player takes damage
    /// @return this countdown
    public TeleportCountdown cancelOnDamage(boolean cancelOnDamage) {
        this.cancelOnDamage = cancelOnDamage;
        return this;
    }

    /// Distance (in blocks) the player may move before the countdown cancels.
    /// Default ~0.1 blocks.
    ///
    /// @param blocks movement distance allowed before cancellation
    /// @return this countdown
    public TeleportCountdown moveThreshold(double blocks) {
        this.moveThresholdSquared = blocks * blocks;
        return this;
    }

    /// Starts the countdown.
    ///
    /// @param eachTick    called once per second remaining, unless the tick was a
    ///                    cancel
    /// @param onCancelled called if the player moved or took damage before
    ///                    completion (may be null)
    ///
    public void start(Consumer<Integer> eachTick, Runnable onCancelled) {
        startLocation = player.getLocation();
        startHealth = player.getHealth();

        countdown.start(seconds -> {
            if (!player.isOnline()) {
                countdown.cancel();
                return null;
            }
            if (hasMovedOrTookDamage()) {
                countdown.cancel();
                FundamentalSounds.tPSFCSimpler(player, "sounds.canceled");
                if (onCancelled != null)
                    onCancelled.run();
                return null;
            }
            FundamentalSounds.tPSFCSimpler(player, "sounds.countdown");
            if (eachTick != null)
                eachTick.accept(seconds);
            return null;
        }, () -> {
            if (!player.isOnline())
                return;
            FundamentalSounds.tPSFCSimpler(player, "sounds.teleport");
            player.teleport(destination);
        });
    }

    /// Checks whether the player has moved too far or taken damage since the last
    /// check.
    ///
    /// @return {@code true} if movement or damage should cancel the countdown
    private boolean hasMovedOrTookDamage() {
        Location now = player.getLocation();
        boolean moved = cancelOnMove && (now.getWorld() != startLocation.getWorld()
                || now.distanceSquared(startLocation) > moveThresholdSquared);
        double health = player.getHealth();
        boolean damaged = cancelOnDamage && health < startHealth;
        // Healing raises the mark, so damage is still noticed if the player regenerated
        // first
        startHealth = Math.max(startHealth, health);
        return moved || damaged;
    }

    /// Cancels the active countdown.
    public void cancel() {
        countdown.cancel();
    }

    /// Gets a copy of the destination location.
    ///
    /// @return a copy of the destination
    public Location getDestination() {
        return destination.clone();
    }
}
