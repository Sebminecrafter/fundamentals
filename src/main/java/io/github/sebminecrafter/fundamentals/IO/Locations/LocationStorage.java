package io.github.sebminecrafter.fundamentals.IO.Locations;

import java.util.UUID;

/// Something that allows for storage of [PlayerLocations] by [UUID]
public interface LocationStorage {
    /// Loads the [PlayerLocations] for a given player
    /// @param player The [UUID] of the player to load [PlayerLocations] for
    /// @return the loaded [PlayerLocations]
        PlayerLocations load(UUID player);

    /// Saves the [PlayerLocations] for a given player
    /// @param player The [UUID] of the player to save [PlayerLocations] for
    /// @param locations The [PlayerLocations] to save
        void save(UUID player, PlayerLocations locations);
}
