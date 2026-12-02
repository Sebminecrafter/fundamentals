package io.github.sebminecrafter.fundamentals.IO;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class Cooldowns {
    private static final Map<String, Map<UUID, Long>> COOLDOWNS = new HashMap<>();

    /** How often expired cooldowns are removed. Cooldowns are not cleared on quit, so relogging can't skip them. */
    private static final long SWEEP_INTERVAL_MS = 60_000L;
    private static long lastSweep = System.currentTimeMillis();

    private Cooldowns() {
        throw new UnsupportedOperationException("Cannot instantiate utility class");
    }

    public static long remainingSeconds(String key, UUID player, int cooldownSeconds) {
        if (cooldownSeconds <= 0) return 0;
        long now = System.currentTimeMillis();
        Long expires = COOLDOWNS.getOrDefault(key, Map.of()).get(player);
        if (expires == null || expires <= now) return 0;
        return Math.max(1, (expires - now + 999) / 1000);
    }

    public static void start(String key, UUID player, int cooldownSeconds) {
        if (cooldownSeconds <= 0) return;
        long now = System.currentTimeMillis();
        sweepExpired(now);
        COOLDOWNS.computeIfAbsent(key, ignored -> new HashMap<>())
                .put(player, now + cooldownSeconds * 1000L);
    }

    /** Removes cooldowns that have run out, at most once per {@link #SWEEP_INTERVAL_MS}. */
    private static void sweepExpired(long now) {
        if (now - lastSweep < SWEEP_INTERVAL_MS) return;
        lastSweep = now;
        COOLDOWNS.values().removeIf(perPlayer -> {
            perPlayer.values().removeIf(expires -> expires <= now);
            return perPlayer.isEmpty();
        });
    }
}
