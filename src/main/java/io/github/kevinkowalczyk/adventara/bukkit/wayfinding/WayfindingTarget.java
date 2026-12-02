package io.github.kevinkowalczyk.adventara.bukkit.wayfinding;

import java.util.Objects;

/** A horizontal destination for the wayfinder; callers map their own location types onto it. */
public record WayfindingTarget(String world, double x, double z) {

    public WayfindingTarget {
        Objects.requireNonNull(world, "world");
        if (world.isBlank()) {
            throw new IllegalArgumentException("world must not be blank");
        }
        if (!Double.isFinite(x) || !Double.isFinite(z)) {
            throw new IllegalArgumentException("coordinates must be finite");
        }
    }
}
