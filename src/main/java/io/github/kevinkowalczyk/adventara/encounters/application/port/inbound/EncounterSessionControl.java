package io.github.kevinkowalczyk.adventara.encounters.application.port.inbound;

import java.util.UUID;
import java.util.concurrent.CompletionStage;

/** Lets platform listeners report what happened to an encounter's enemies. */
public interface EncounterSessionControl {
    /**
     * Stops a running session and removes its remaining enemies.
     *
     * @param sessionId session to stop
     * @return completes with whether a running session was stopped
     */
    CompletionStage<Boolean> stop(UUID sessionId);

    /** Records that a tracked enemy was defeated, which may advance or finish the session. */
    void enemyDefeated(UUID entityId);

    /**
     * Records that a tracked enemy disappeared without being defeated. The session is stopped,
     * and the player is told the encounter was aborted after the cleanup attempt, also when the
     * cleanup failed. Untracked entities and sessions that are already stopping are ignored.
     *
     * @param entityId entity that was removed
     * @param cause platform description of the removal, used for logging
     */
    void enemyRemoved(UUID entityId, String cause);
}
