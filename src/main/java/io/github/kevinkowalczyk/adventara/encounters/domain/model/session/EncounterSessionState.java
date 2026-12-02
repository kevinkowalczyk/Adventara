package io.github.kevinkowalczyk.adventara.encounters.domain.model.session;

import java.util.Objects;

/** A reservation remains held in every state, until all session entities have been removed. */
public enum EncounterSessionState {
    STARTING,
    WAITING,
    RUNNING,
    STOPPING;

    /**
     * Defines legal lifecycle transitions; repeating a state is harmless, including cleanup retry.
     * Wave identity and enemy-count guards are enforced by the session coordinating this state.
     *
     * @param next the requested state
     * @return whether the transition is permitted without reviving a stopped session
     */
    public boolean canTransitionTo(EncounterSessionState next) {
        Objects.requireNonNull(next, "next");
        if (this == next) {
            return true;
        }
        return switch (this) {
            case STARTING -> next == RUNNING || next == STOPPING;
            case WAITING -> next == STARTING || next == STOPPING;
            case RUNNING -> next == WAITING || next == STOPPING;
            case STOPPING -> false;
        };
    }
}
