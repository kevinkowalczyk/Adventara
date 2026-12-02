package io.github.kevinkowalczyk.adventara.encounters.domain.model;

import java.util.List;

/** Ordered enemy groups, with a nonnegative pause before this wave starts. */
public record EncounterWave(int delaySeconds, List<EncounterEnemy> enemies) {
    public EncounterWave {
        if (delaySeconds < 0) {
            throw new IllegalArgumentException("Wave delay must not be negative");
        }
        enemies = List.copyOf(enemies);
        if (enemies.isEmpty()) {
            throw new IllegalArgumentException("Wave must contain enemies");
        }
    }
}
