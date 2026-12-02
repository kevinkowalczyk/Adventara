package io.github.kevinkowalczyk.adventara.skills.application.model;

import java.time.Duration;
import java.util.Objects;

/**
 * Result of an activation attempt.
 *
 * @param result why the attempt succeeded or was rejected
 * @param remainingCooldown time left on the ability's cooldown when it was rejected for being on
 *        cooldown; zero otherwise
 */
public record ActivationOutcome(ActivationResult result, Duration remainingCooldown) {
    public ActivationOutcome {
        Objects.requireNonNull(result, "result");
        Objects.requireNonNull(remainingCooldown, "remainingCooldown");
    }

    public static ActivationOutcome of(ActivationResult result) {
        return new ActivationOutcome(result, Duration.ZERO);
    }
}
