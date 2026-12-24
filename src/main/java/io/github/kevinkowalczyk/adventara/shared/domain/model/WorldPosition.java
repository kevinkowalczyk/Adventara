package io.github.kevinkowalczyk.adventara.shared.domain.model;

import java.util.Objects;

/**
 * An immutable horizontal position in a named world.
 *
 * @param worldName the world name used in configuration files
 * @param x the exact X coordinate
 * @param z the exact Z coordinate
 */
public record WorldPosition(String worldName, double x, double z) {

    public WorldPosition {
        Objects.requireNonNull(worldName, "worldName");

        if (worldName.isBlank()) {
            throw new IllegalArgumentException("worldName must not be blank");
        }
        if (!Double.isFinite(x) || !Double.isFinite(z)) {
            throw new IllegalArgumentException("Coordinates must be finite");
        }
    }
}