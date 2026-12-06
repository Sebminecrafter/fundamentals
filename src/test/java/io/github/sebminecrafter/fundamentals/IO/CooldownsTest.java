package io.github.sebminecrafter.fundamentals.IO;

import io.github.sebminecrafter.fundamentals.TestLog;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CooldownsTest {
    // The cooldowns are shared by everything, so each test uses its own key and player

    @Test
    void thereIsNoCooldownBeforeOneStarts() {
        TestLog.log("Cooldowns: there is no cooldown before one starts");
        assertEquals(0, Cooldowns.remainingSeconds("no-cooldown", UUID.randomUUID(), 10));
    }

    @Test
    void aStartedCooldownCountsDown() {
        TestLog.log("Cooldowns: a started cooldown counts down");
        UUID player = UUID.randomUUID();
        Cooldowns.start("started", player, 10);

        long remaining = Cooldowns.remainingSeconds("started", player, 10);
        assertTrue(remaining >= 1 && remaining <= 10, "remaining was " + remaining);
    }

    @Test
    void cooldownsAreSeparatePerPlayerAndPerKey() {
        TestLog.log("Cooldowns: cooldowns are separate per player and per key");
        UUID player = UUID.randomUUID();
        Cooldowns.start("separate-a", player, 10);

        assertEquals(0, Cooldowns.remainingSeconds("separate-b", player, 10));
        assertEquals(0, Cooldowns.remainingSeconds("separate-a", UUID.randomUUID(), 10));
    }

    @Test
    void aCooldownOfZeroOrLessIsDisabled() {
        TestLog.log("Cooldowns: a cooldown of zero or less is disabled");
        UUID player = UUID.randomUUID();

        Cooldowns.start("disabled", player, 0);
        Cooldowns.start("disabled", player, -5);
        assertEquals(0, Cooldowns.remainingSeconds("disabled", player, 10));

        // Also when the cooldown is turned off in the config after it was started
        Cooldowns.start("turned-off", player, 10);
        assertEquals(0, Cooldowns.remainingSeconds("turned-off", player, 0));
    }

    @Test
    void aCooldownEndsOnceItsTimeIsUp() throws InterruptedException {
        TestLog.log("Cooldowns: a cooldown ends once its time is up");
        UUID player = UUID.randomUUID();
        Cooldowns.start("expires", player, 1);
        assertTrue(Cooldowns.remainingSeconds("expires", player, 1) >= 1);

        Thread.sleep(1200);
        assertEquals(0, Cooldowns.remainingSeconds("expires", player, 1));
    }
}
