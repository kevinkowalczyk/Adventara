package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator;

/** One semantic error, identifying the encounter and its YAML field path. */
public record EncounterValidationResult(String encounterId, String field, String message) {
    public EncounterValidationResult {
        if (encounterId == null || encounterId.isBlank()) {
            encounterId = "<unknown>";
        }
    }

    @Override
    public String toString() {
        return "Encounter: " + encounterId + " - " + field + ": " + message;
    }
}
