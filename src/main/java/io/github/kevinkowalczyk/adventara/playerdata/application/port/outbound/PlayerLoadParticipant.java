package io.github.kevinkowalczyk.adventara.playerdata.application.port.outbound;

import java.util.UUID;

/**
 * A feature's work while a player logs in, after every player-data part has been published to the
 * caches. All methods are optional. A thrown exception fails the login.
 */
public interface PlayerLoadParticipant {

    /**
     * Brings the player's data in line with the current definitions. Runs on the database worker
     * during pre-login and may write to the database.
     */
    default void reconcile(UUID player) {
    }

    /**
     * Finishes the load, after every participant has reconciled. Runs under the login guard, so it
     * must be short and must not access the database.
     */
    default void completeLoad(UUID player) {
    }

    /**
     * Runs unlock checks after the join, in the player's context. Participants run in the order of
     * their Spring {@code @Order}.
     */
    default void unlock(UUID player) {
    }
}
