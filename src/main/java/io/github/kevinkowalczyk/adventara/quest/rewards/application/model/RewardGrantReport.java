package io.github.kevinkowalczyk.adventara.quest.rewards.application.model;

import java.util.List;

/**
 * Immutable outcomes for a single ordered pass; it is not an idempotent delivery order.
 *
 * @param entries results in configured order, with one entry per requested reward
 */
public record RewardGrantReport(List<RewardGrantEntry> entries) {

    public RewardGrantReport {
        entries = List.copyOf(entries);
    }

    /** Computes aggregate success without concealing missing currency behind an item fallback. */
    public RewardGrantStatus status() {
        if (entries.stream().allMatch(entry -> entry.result().status() == RewardDeliveryStatus.SUCCESS)) {
            return RewardGrantStatus.COMPLETED;
        }
        return entries.stream().anyMatch(RewardGrantEntry::delivered)
                ? RewardGrantStatus.PARTIALLY_GRANTED : RewardGrantStatus.FAILED;
    }
}
