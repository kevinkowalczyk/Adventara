package io.github.kevinkowalczyk.adventara.quest.rewards.application.model;

/** Overall outcome: missing currency with successful item fallback is still partial delivery. */
public enum RewardGrantStatus {
    COMPLETED, PARTIALLY_GRANTED, FAILED
}
