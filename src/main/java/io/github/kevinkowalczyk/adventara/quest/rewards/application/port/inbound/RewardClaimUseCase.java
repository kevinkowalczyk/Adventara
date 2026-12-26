package io.github.kevinkowalczyk.adventara.quest.rewards.application.port.inbound;

import java.util.UUID;

/** Delivers the stored reward claims of completed quests. */
public interface RewardClaimUseCase {

    /**
     * Attempts every open claim of the player once, oldest first. Delivered claims are removed.
     * A claim whose attempt certainly had no effect stays open for a later call; one that may have had
     * an effect becomes uncertain and is never attempted again.
     *
     * <p>The caller must execute in the player's owning context; delivery is synchronous. A player
     * without loaded data is ignored.</p>
     */
    void deliverOpenClaims(UUID player);
}
