package de.htwsaar.stl.adventara.encounters.infrastructure.definition.exception;

import de.htwsaar.stl.adventara.encounters.domain.exception.EncounterException;

public class EncounterParseException extends EncounterException {
    public EncounterParseException(String message, Throwable cause) {
        super(message, cause);
    }
}
