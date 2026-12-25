package io.github.kevinkowalczyk.adventara.quest.rewards.application.port.inbound;

import java.util.UUID;

/** Delivers the stored reward claims of completed quests. */
public interface RewardClaimUseCase {

    /**
     * Attempts every open claim of the player once, oldest first. The claims are first stored as being in
     * delivery; only then are the rewards handed out in the player's context. So a server crash can never
     * lead to a second delivery. The call returns before that and does not block.
     *
     * <p>Delivered claims are removed. A claim whose attempt certainly had no effect, or that could not be
     * stored, stays open for a later call; one that may have had an effect becomes uncertain and is never
     * attempted again. Afterwards a {@code RewardDeliveryFinishedEvent} is published for each quest. A
     * player without loaded data or without open claims is ignored.</p>
     */
    void deliverOpenClaims(UUID player);
}
