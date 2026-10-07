package de.htwsaar.stl.adventara.encounters.domain.service;

import de.htwsaar.stl.adventara.encounters.domain.model.session.EncounterSession;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletionStage;

/** Coordinates initial encounter starts, exclusive reservations and explicit cleanup. */
public interface EncounterService {
    /**
     * Reserves an encounter and spawns its first wave after that wave's configured delay.
     * Further waves and automatic timeout handling are not part of this initial lifecycle.
     * Concurrent calls for the same encounter cannot create a second session.
     *
     * @param playerId the single player assigned to the session
     * @param npcId the NPC requesting help
     * @param encounterId the loaded definition to start
     * @return the outcome after spawning or rollback; exceptional if cleanup fails,
     *         with the reservation retained for a subsequent stop retry
     */
    CompletionStage<EncounterStartResult> start(UUID playerId, String npcId, String encounterId);

    /**
     * Stops a session, waits for pending spawning and removes all its entities.
     * Calls during an existing cleanup share that operation. Failed removals remain tracked
     * and can be retried; cancelling the returned stage does not cancel cleanup.
     *
     * @param sessionId the exact session to stop; stale IDs cannot stop a replacement session
     * @return true once that session has been cleaned up, or false when the ID is unknown;
     *         exceptional if any removal fails
     */
    CompletionStage<Boolean> stop(UUID sessionId);

    /**
     * Looks up the reservation for a definition, including starting and stopping sessions.
     *
     * @param encounterId the encounter definition ID
     * @return a detached immutable snapshot, or empty when no session is reserved
     */
    Optional<EncounterSession> findSession(String encounterId);

    /**
     * Resolves an entity to the session owning it, until its removal succeeds.
     *
     * @param entityId the spawned entity's ID
     * @return a detached immutable session snapshot, or empty for unowned entities
     */
    Optional<EncounterSession> findSessionByEntity(UUID entityId);
}
