package io.github.kevinkowalczyk.adventara.playerdata.application.port.outbound;

import java.util.UUID;
import java.util.concurrent.CompletionStage;

/**
 * A feature's work that changes player data and therefore must finish before the final save of a
 * session. All participants are started, and all of them are awaited.
 */
public interface PlayerSessionEndParticipant {

    /**
     * Finishes the work of one login before its logout save. A failure fails the logout and keeps
     * the player's data cached.
     */
    CompletionStage<Void> beforeLogoutSave(UUID player, long generation);

    /** Finishes the work of all players before the shutdown save. A failure does not stop the save. */
    CompletionStage<Void> beforeShutdownSave();
}
