package de.htwsaar.stl.adventara.encounters.domain.service;

import de.htwsaar.stl.adventara.encounters.domain.model.session.EncounterSession;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletionStage;

/** Coordinates exclusive encounter sessions, waves and cleanup independently of the platform. */
public interface EncounterService {
    /**
     * Reserves an encounter and spawns its first wave after that wave's configured delay.
     * Each later wave starts after the previous wave is defeated and its own delay elapses.
     * Automatic timeout handling is not part of this lifecycle yet.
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
     * Records the death of a tracked enemy. Duplicate and unrelated deaths are ignored.
     * The final death advances the wave or releases a fully completed session.
     *
     * @param entityId the enemy that has died, regardless of which player dealt the final damage
     */
    void enemyDefeated(UUID entityId);

    /**
     * Lists a player's active reservations, including waiting and stopping sessions.
     *
     * @param playerId the player assigned to the sessions
     * @return immutable snapshots used for player departure and platform presentation
     */
    List<EncounterSession> findSessionsForPlayer(UUID playerId);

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
