package io.github.kevinkowalczyk.adventara.campaign.application.model;

import java.util.Objects;

/** World position exposed to guidance consumers without a Bukkit dependency. */
public record GuidanceLocation(String world, double x, double y, double z) {

    public GuidanceLocation {
        Objects.requireNonNull(world, "world");
        if (world.isBlank()) {
            throw new IllegalArgumentException("world must not be blank");
        }
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) {
            throw new IllegalArgumentException("coordinates must be finite");
        }
    }
}
