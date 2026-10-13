package de.htwsaar.stl.adventara.quest.domain.model;

import de.htwsaar.stl.adventara.quest.domain.enums.RewardType;
import java.util.Objects;

/**
 * Money or skill XP, granted without an item definition.
 *
 * @param type the built-in kind
 * @param amount coins or base skill XP
 */
public record BuiltInReward(RewardType type, int amount) implements Reward {

    public BuiltInReward {
        Objects.requireNonNull(type, "type");
        if (amount < 1) {
            throw new IllegalArgumentException("Reward amount must be positive");
        }
    }

    @Override
    public String name() {
        return type.name();
    }
}
