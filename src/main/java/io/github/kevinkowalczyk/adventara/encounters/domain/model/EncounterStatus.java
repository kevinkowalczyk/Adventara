package io.github.kevinkowalczyk.adventara.encounters.domain.model;

import java.util.Objects;

public enum EncounterStatus {
    INCOMPLETE,
    FAILED,
    COMPLETED;

    /**
     * Checks the result lifecycle without introducing a persistent running state.
     *
     * @param status the nonnull desired outcome
     * @return whether this outcome permits a different target outcome
     */
    public boolean canTransitionTo(EncounterStatus status) {
        Objects.requireNonNull(status, "status");
        return switch (this) {
            case INCOMPLETE -> status == FAILED || status == COMPLETED;
            case FAILED -> status == COMPLETED;
            case COMPLETED -> false;
        };
    }
}
