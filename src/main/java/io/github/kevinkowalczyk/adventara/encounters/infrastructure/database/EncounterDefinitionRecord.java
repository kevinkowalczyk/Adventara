package io.github.kevinkowalczyk.adventara.encounters.infrastructure.database;

import java.util.Objects;

/** Identifies an encounter definition by its stable YAML key. */
public record EncounterDefinitionRecord(String definitionKey) {
    public EncounterDefinitionRecord {
        Objects.requireNonNull(definitionKey, "definitionKey");
        if (definitionKey.isBlank()) {
            throw new IllegalArgumentException("Encounter definition key must not be blank");
        }
    }
}
