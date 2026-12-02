package io.github.kevinkowalczyk.adventara.notification.application.port.inbound;

import java.util.UUID;

/** Prepares one welcome summary for a successfully loaded player. */
public interface ReadyQuestWelcome {

    /**
     * Submits a ready-quest summary when the login is still current and rewards await collection.
     * Call from the originating player's owning execution context after all post-load checks.
     * The output adapter owns queue dispatch; return does not confirm delivery. Stale, failed
     * or unavailable logins and players without ready quests produce no notification.
     *
     * @param playerId recipient whose quests have finished loading
     * @param generation originating login generation, used to reject obsolete load signals
     */
    void welcome(UUID playerId, long generation);
}
