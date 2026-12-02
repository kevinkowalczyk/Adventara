package io.github.kevinkowalczyk.adventara.encounters.domain.model;

import java.util.Objects;

/** Surface spawn distribution in one named world and a positive horizontal radius. */
public record EncounterSpawn(String world, EncounterCenter center, double radius) {
    public EncounterSpawn {
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(center, "center");
        if (world.isBlank()) {
            throw new IllegalArgumentException("Spawn world must not be blank");
        }
        if (!Double.isFinite(radius) || radius <= 0) {
            throw new IllegalArgumentException("Spawn radius must be finite and positive");
        }
    }
}
