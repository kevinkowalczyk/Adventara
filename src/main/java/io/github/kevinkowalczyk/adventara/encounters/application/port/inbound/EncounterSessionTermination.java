package io.github.kevinkowalczyk.adventara.encounters.application.port.inbound;

import java.util.UUID;
import java.util.concurrent.CompletionStage;

/** Ends sessions when a player leaves or the plugin shuts down. */
public interface EncounterSessionTermination {
    /**
     * Stops all sessions of a login and waits until their outcomes were applied, not until the
     * enemies were removed.
     *
     * @param playerId player who left
     * @param playerGeneration login generation whose sessions are stopped
     */
    CompletionStage<Void> stopForPlayer(UUID playerId, long playerGeneration);

    /** Stops every session, rejects new starts and waits until outcomes were applied. */
    CompletionStage<Void> shutdownSessions();
}
