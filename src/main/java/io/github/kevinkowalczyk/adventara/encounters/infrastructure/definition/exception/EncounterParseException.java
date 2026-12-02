package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.exception;

import io.github.kevinkowalczyk.adventara.encounters.domain.exception.EncounterException;

public class EncounterParseException extends EncounterException {
    public EncounterParseException(String message, Throwable cause) {
        super(message, cause);
    }
}
