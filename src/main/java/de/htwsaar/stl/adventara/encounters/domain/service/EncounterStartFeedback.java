package de.htwsaar.stl.adventara.encounters.domain.service;

import java.util.UUID;

/** Delivers encounter outcomes without exposing a player or platform API to coordination code. */
public interface EncounterStartFeedback {
    /**
     * Reports the completed start attempt in the player's owning execution context.
     * Offline players may be ignored.
     *
     * @param playerId the player who explicitly requested the encounter
     * @param result the start outcome, including failed starts whose cleanup could not complete
     */
    void send(UUID playerId, EncounterStartResult result);
}
