package de.htwsaar.stl.adventara.quest.rewards.application.model;

import de.htwsaar.stl.adventara.quest.domain.enums.RewardType;
import java.util.Objects;

/**
 * Immutable snapshot of one configured reward, without live player or item objects.
 *
 * @param type configured reward identity
 * @param amount positive quantity or base skill XP
 */
public record RewardGrantRequest(RewardType type, int amount) {

    public RewardGrantRequest {
        Objects.requireNonNull(type, "type");
        if (amount <= 0) {
            throw new IllegalArgumentException("Reward amount must be positive");
        }
    }
}
