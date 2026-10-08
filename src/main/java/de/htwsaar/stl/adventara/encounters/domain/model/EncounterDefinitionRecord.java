package de.htwsaar.stl.adventara.encounters.domain.model;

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
