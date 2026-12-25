package io.github.kevinkowalczyk.adventara.quest.rewards.application.model;

/** Outcome of one inventory, economy or skill operation. */
public enum RewardDeliveryStatus {
    SUCCESS,
    PLAYER_UNAVAILABLE,
    ECONOMY_UNAVAILABLE,
    /** The operation certainly had no effect, so it may be attempted again. */
    REJECTED,
    /** The operation may have had an effect, so repeating it could deliver twice. */
    UNCERTAIN
}
