package io.github.kevinkowalczyk.adventara.encounters.domain.exception;

import java.util.Objects;
import java.util.UUID;

/** A failed spawn whose partial entity could not be removed and must remain tracked for cleanup. */
public class EncounterSpawnException extends RuntimeException {
    private final UUID entityId;

    public EncounterSpawnException(UUID entityId, Throwable cause) {
        super("Cannot finish spawning or remove encounter entity " + entityId, cause);
        this.entityId = Objects.requireNonNull(entityId, "entityId");
    }

    public UUID entityId() {
        return entityId;
    }
}
