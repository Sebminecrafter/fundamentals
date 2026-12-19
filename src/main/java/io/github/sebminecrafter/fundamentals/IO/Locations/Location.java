package io.github.sebminecrafter.fundamentals.IO.Locations;

import java.util.UUID;

/// Stores a location as an easily serializable record.
///
/// Not to be confused with `org.bukkit.Location`.
///
/// @param world The {@link UUID} of the world this location pertains to
/// @param x     The x position for this location
/// @param y     The y position for this location
/// @param z     The z position for this location
/// @param yaw   The yaw for this location
/// @param pitch The pitch for this location
///
public record Location(
        UUID world,
        double x,
        double y,
        double z,
        float yaw,
        float pitch
) {}
