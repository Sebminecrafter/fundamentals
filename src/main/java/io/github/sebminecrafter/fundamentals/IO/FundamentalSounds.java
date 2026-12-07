package io.github.sebminecrafter.fundamentals.IO;

import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

import static io.github.sebminecrafter.fundamentals.Main.config;
import static io.github.sebminecrafter.fundamentals.Main.logger;

public class FundamentalSounds {
    /** Sound names that have already been reported as invalid, so the warning is only logged once. */
    private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

    /** Plays {@code sound} (like {@code entity.player.teleport}) to the player. A blank sound plays nothing. */
    public static void tryPlaySound(Player receiver, String sound, float volume, float pitch) {
        if (sound == null || sound.isBlank()) return;

        NamespacedKey key = NamespacedKey.fromString(sound.trim().toLowerCase(Locale.ROOT));
        Sound receiveSound = key == null ? null : Registry.SOUNDS.get(key);
        if (receiveSound == null) {
            if (WARNED.add(sound)) {
                logger.log(Level.WARNING, "Config warning: Unknown sound '" + sound + "'!");
            }
            return;
        }
        receiver.playSound(receiver, receiveSound, volume, pitch);
    }
    /** Gets config key {@code path} and plays the value (sound key) to the player with {@code volume} and {@code pitch} */
    public static void tryPlaySoundFromConfig(Player receiver, String path, float volume, float pitch) {
        tryPlaySound(receiver, config.getString(path), volume, pitch);
    }
    /** Gets config key {@code path} and plays the value (sound key) to the player with volume and pitch 1 */
    public static void tPSFCSimpler(Player receiver, String path) {
        tryPlaySoundFromConfig(receiver, path, 1, 1);
    }
}
