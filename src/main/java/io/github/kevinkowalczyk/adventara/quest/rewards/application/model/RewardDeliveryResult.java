package io.github.kevinkowalczyk.adventara.quest.rewards.application.model;

import java.util.Objects;

/**
 * Result of a single attempt; operations are never automatically retried.
 *
 * @param status typed outcome of the attempted operation
 * @param detail diagnostic description, without credentials or platform objects
 */
public record RewardDeliveryResult(RewardDeliveryStatus status, String detail) {

    public RewardDeliveryResult {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(detail, "detail");
    }

    public static RewardDeliveryResult success() {
        return new RewardDeliveryResult(RewardDeliveryStatus.SUCCESS, "Granted");
    }

    public static RewardDeliveryResult playerUnavailable() {
        return new RewardDeliveryResult(RewardDeliveryStatus.PLAYER_UNAVAILABLE,
                "Player is not available for reward delivery");
    }

    public static RewardDeliveryResult economyUnavailable() {
        return new RewardDeliveryResult(RewardDeliveryStatus.ECONOMY_UNAVAILABLE,
                "No economy provider is available");
    }

    public static RewardDeliveryResult rejected(String detail) {
        return new RewardDeliveryResult(RewardDeliveryStatus.REJECTED, detail);
    }

    public static RewardDeliveryResult uncertain(String detail) {
        return new RewardDeliveryResult(RewardDeliveryStatus.UNCERTAIN, detail);
    }
}
