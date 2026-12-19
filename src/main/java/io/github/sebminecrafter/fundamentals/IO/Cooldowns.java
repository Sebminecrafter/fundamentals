package io.github.sebminecrafter.fundamentals.IO;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/// Manages command cooldowns for Fundamentals
public final class Cooldowns {
    /// A map of command name to map of player uuid to remaining seconds
    private static final Map<String, Map<UUID, Long>> COOLDOWNS = new HashMap<>();
    /// How often expired cooldowns are removed. Cooldowns are not cleared on quit, so relogging can't skip them.
    private static final long SWEEP_INTERVAL_MS = 60_000L;
    /// Stores when the cooldowns were last swept
    private static long lastSweep = System.currentTimeMillis();

    /// Prevent instantiation
    private Cooldowns() {}

    /// Gets the remaining seconds for a command name and player
    /// @param key The command name to check the cooldown for
    /// @param player The player to check the cooldown for
    /// @param cooldownSeconds The total seconds that the command has as its cooldown
    /// @return The amount of seconds left
    ///
    public static long remainingSeconds(String key, UUID player, int cooldownSeconds) {
        if (cooldownSeconds <= 0) return 0;
        long now = System.currentTimeMillis();
        Long expires = COOLDOWNS.getOrDefault(key, Map.of()).get(player);
        if (expires == null || expires <= now) return 0;
        return Math.max(1, (expires - now + 999) / 1000);
    }

    /// Starts a cooldown for a command for a player
    /// @param key The command to start the cooldown for
    /// @param player The player to start the cooldown for
    /// @param cooldownSeconds The length of the cooldown, in seconds
    ///
    public static void start(String key, UUID player, int cooldownSeconds) {
        if (cooldownSeconds <= 0) return;
        long now = System.currentTimeMillis();
        sweepExpired(now);
        COOLDOWNS.computeIfAbsent(key, ignored -> new HashMap<>())
                .put(player, now + cooldownSeconds * 1000L);
    }

    /// Removes cooldowns that have run out, at most once per `.SWEEP_INTERVAL_MS`.
    /// @param now The current time in milliseconds, as a long
    ///
    private static void sweepExpired(long now) {
        if (now - lastSweep < SWEEP_INTERVAL_MS) return;
        lastSweep = now;
        COOLDOWNS.values().removeIf(perPlayer -> {
            perPlayer.values().removeIf(expires -> expires <= now);
            return perPlayer.isEmpty();
        });
    }
}
