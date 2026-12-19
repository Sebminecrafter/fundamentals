package io.github.sebminecrafter.fundamentals.IO.Locations;

import java.util.UUID;

/// A named warp's destination and the UUID of its owner.
///
/// @param location the stored destination
/// @param owner    the UUID of the player who created the warp
public record Warp(Location location, UUID owner) {
    /// Gets the destination world's UUID.
    ///
    /// @return the world's UUID
    public UUID world() {
        return location.world();
    }

    /// Gets the destination X coordinate.
    ///
    /// @return the X coordinate
    public double x() {
        return location.x();
    }

    /// Gets the destination Y coordinate.
    ///
    /// @return the Y coordinate
    public double y() {
        return location.y();
    }

    /// Gets the destination Z coordinate.
    ///
    /// @return the Z coordinate
    public double z() {
        return location.z();
    }

    /// Gets the destination yaw.
    ///
    /// @return the yaw
    public float yaw() {
        return location.yaw();
    }

    /// Gets the destination pitch.
    ///
    /// @return the pitch
    public float pitch() {
        return location.pitch();
    }
}
