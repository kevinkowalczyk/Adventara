package io.github.kevinkowalczyk.adventara.encounters.domain.exception;

/** Base exception for encounter definition failures. */
public class EncounterException extends RuntimeException {
    public EncounterException(String message) {
        super(message);
    }

    public EncounterException(String message, Throwable cause) {
        super(message, cause);
    }
}
