package de.htwsaar.stl.adventara.quest.domain.model;

import de.htwsaar.stl.adventara.quest.domain.enums.RewardType;
import java.util.Objects;

/**
 * Immutable reward granted when a quest is completed.
 *
 * @param type the kind of reward
 * @param amount how many units of the reward are granted
 */
public record Reward(RewardType type, int amount) {
    public Reward {
        Objects.requireNonNull(type, "type");
    }
}
