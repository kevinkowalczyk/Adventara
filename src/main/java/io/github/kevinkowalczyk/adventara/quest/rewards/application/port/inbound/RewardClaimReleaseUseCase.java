package io.github.kevinkowalczyk.adventara.quest.rewards.application.port.inbound;

import java.util.UUID;

/**
 * Reopens reward claims that were stored as being in delivery but not handed out before the session ended.
 * Otherwise the final save would keep them in delivery, and the next login would treat them as uncertain.
 * Deliveries that still wait do nothing afterwards.
 */
public interface RewardClaimReleaseUseCase {

    /** Must be called in the player's context, before the final save of the session. */
    void releaseWaitingClaims(UUID player);

    /** Releases the claims of every loaded player, before the shutdown save. */
    void releaseAllWaitingClaims();
}
