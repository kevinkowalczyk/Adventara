package io.github.kevinkowalczyk.adventara.quest.rewards.application.model;

import io.github.kevinkowalczyk.adventara.quest.domain.model.Reward;
import java.util.Objects;
import java.util.Optional;

/**
 * Both attempts for one reward; a fallback is only used when economy is unavailable.
 *
 * @param index zero-based position in the original list, including duplicates
 * @param reward the configured reward
 * @param result primary operation outcome
 * @param fallback optional historical gold-nugget fallback outcome
 */
public record RewardGrantEntry(int index, Reward reward,
        RewardDeliveryResult result, Optional<RewardDeliveryResult> fallback) {

    public RewardGrantEntry {
        if (index < 0) {
            throw new IllegalArgumentException("Reward index must not be negative");
        }
        Objects.requireNonNull(reward, "reward");
        Objects.requireNonNull(result, "result");
        Objects.requireNonNull(fallback, "fallback");
    }

    /** Returns whether either attempt reported successful delivery, without implying rollback. */
    public boolean delivered() {
        return result.status() == RewardDeliveryStatus.SUCCESS
                || fallback.filter(value -> value.status() == RewardDeliveryStatus.SUCCESS).isPresent();
    }
}
