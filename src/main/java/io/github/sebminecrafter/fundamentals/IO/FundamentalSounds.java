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

/// Handles playing sounds properly
public class FundamentalSounds {
    /// Sound names that have already been reported as invalid, so the warning is only logged once.
    private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

    /// Prevent instantiation
    private FundamentalSounds() {}

    /// Plays `sound` (like `entity.player.teleport`) to the player. A blank sound plays nothing.
    /// @param receiver The {@link Player} to receive the sound
    /// @param sound The sound key to play (e.g. `"block.note_block.bass"`)
    /// @param volume The volume of the sound (e.g. `1.0f`)
    /// @param pitch The pitch of the sound (e.g. `1.0f`)
    ///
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

    /// Gets config key `path` and plays the sound to the receiver
    /// @param receiver The {@link Player} to receive the sound
    /// @param path The path to the sound key in `Main.config`
    /// @param volume The volume of the sound (e.g. `1.0f`)
    /// @param pitch The pitch of the sound (e.g. `1.0f`)
    ///
    public static void tryPlaySoundFromConfig(Player receiver, String path, float volume, float pitch) {
        tryPlaySound(receiver, config.getString(path), volume, pitch);
    }

    /// Gets config key `path` and plays the sound to the receiver,
    /// with volume and pitch 1
    /// @param receiver The {@link Player} to receive the sound
    /// @param path The path to the sound key in `Main.config`
    ///
    public static void tPSFCSimpler(Player receiver, String path) {
        tryPlaySoundFromConfig(receiver, path, 1, 1);
    }
}
