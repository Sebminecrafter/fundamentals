package io.github.sebminecrafter.fundamentals.IO.Locations;

import java.util.UUID;

/// Something that allows for storage of {@link PlayerLocations} by {@link UUID}
public interface LocationStorage {
    /// Loads the {@link PlayerLocations} for a given player
    /// @param player The {@link UUID} of the player to load {@link PlayerLocations} for
    /// @return the loaded {@link PlayerLocations}
    ///
    PlayerLocations load(UUID player);

    /// Saves the {@link PlayerLocations} for a given player
    /// @param player The {@link UUID} of the player to save {@link PlayerLocations} for
    /// @param locations The {@link PlayerLocations} to save
    ///
    void save(UUID player, PlayerLocations locations);
}
