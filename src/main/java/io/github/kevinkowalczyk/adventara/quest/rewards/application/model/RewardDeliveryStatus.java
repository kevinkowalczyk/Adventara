package io.github.kevinkowalczyk.adventara.quest.rewards.application.model;

/** Outcome of one inventory, economy or skill operation; failure does not imply rollback. */
public enum RewardDeliveryStatus {
    SUCCESS, PLAYER_UNAVAILABLE, ECONOMY_UNAVAILABLE, FAILED
}
