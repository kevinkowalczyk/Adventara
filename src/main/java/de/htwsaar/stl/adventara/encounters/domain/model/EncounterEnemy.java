package de.htwsaar.stl.adventara.encounters.domain.model;

import de.htwsaar.stl.adventara.gameplay.domain.model.EnemyKey;
import java.util.Objects;

/** A typed entity target and the positive number of enemies configured for a wave. */
public record EncounterEnemy(EnemyKey target, int amount) {

    public EncounterEnemy {
        Objects.requireNonNull(target, "target");
        if (amount <= 0) {
            throw new IllegalArgumentException("Enemy amount must be positive");
        }
    }

}
