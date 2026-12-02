package io.github.kevinkowalczyk.adventara.skills.application.model;

import java.util.Objects;

/**
 * Result of one absolute effect assignment, without live platform state.
 *
 * @param status actual outcome after execution or rejection
 * @param detail diagnostic description of the outcome
 */
public record PassiveEffectResult(PassiveEffectStatus status, String detail) {

    public PassiveEffectResult {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(detail, "detail");
    }

    public static PassiveEffectResult applied() {
        return new PassiveEffectResult(PassiveEffectStatus.APPLIED, "Effect applied");
    }

    public static PassiveEffectResult playerUnavailable() {
        return new PassiveEffectResult(PassiveEffectStatus.PLAYER_UNAVAILABLE,
                "Player disconnected or retired before effect application");
    }

    public static PassiveEffectResult unsupported() {
        return new PassiveEffectResult(PassiveEffectStatus.UNSUPPORTED,
                "No platform effect is registered for this ability");
    }

    public static PassiveEffectResult failed(String detail) {
        return new PassiveEffectResult(PassiveEffectStatus.FAILED, detail);
    }
}
