package io.github.kevinkowalczyk.adventara.skills.application.model;

/** Actual outcome, including disconnect or retirement before a queued effect can run. */
public enum PassiveEffectStatus {
    APPLIED, PLAYER_UNAVAILABLE, UNSUPPORTED, FAILED
}
