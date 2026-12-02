package io.github.kevinkowalczyk.adventara.encounters.domain.model;

import java.util.List;
import java.util.Objects;

/** Immutable encounter definition; contains no session, entities or runtime progress. */
public record Encounter(String id, EncounterSpawn spawn, List<EncounterWave> waves,
        int timeoutSeconds) {
    public Encounter {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(spawn, "spawn");
        if (id.isBlank()) {
            throw new IllegalArgumentException("Encounter id must not be blank");
        }
        waves = List.copyOf(waves);
        if (waves.isEmpty()) {
            throw new IllegalArgumentException("Encounter must contain waves");
        }
        if (timeoutSeconds <= 0) {
            throw new IllegalArgumentException("Encounter timeout must be positive");
        }
    }
}
