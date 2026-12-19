package io.github.sebminecrafter.fundamentals.IO.Locations;

import java.util.HashMap;
import java.util.Map;

/// Stores named home locations for a player.
public final class PlayerLocations {

    /// Homes keyed by their player-facing names.
    private final Map<String, Location> homes = new HashMap<>();

    /// Creates an empty set of player locations.
    public PlayerLocations() {
    }

    /// Gets the map of named homes.
    ///
    /// @return the mutable map of home names to locations
    public Map<String, Location> getHomes() {
        return homes;
    }
}
