package io.github.kevinkowalczyk.adventara.achievement.application.port.inbound;

import java.util.UUID;

/** Finishes a player's achievement load after the source caches were populated. */
public interface AchievementLoadCompletion {
    /**
     * Reconciles buffered actions and source observations, then evaluates all definitions.
     * The caller must guard this short operation with the current player-load session token.
     *
     * @param playerId player whose source caches were successfully loaded
     * @throws RuntimeException if a canonical progress source cannot be read
     */
    void completeLoad(UUID playerId);
}
