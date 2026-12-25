package io.github.kevinkowalczyk.adventara.quest.domain.log;

/** Where the delivery of a {@link RewardClaim} stands. A delivered claim is removed, so it has no state. */
public enum RewardClaimState {
    /** Nothing was delivered yet; the claim may be delivered. */
    OPEN,
    /** A delivery was started and its outcome is not recorded yet. */
    DELIVERING,
    /** A delivery may have taken effect; it is never repeated automatically. */
    UNCERTAIN
}
