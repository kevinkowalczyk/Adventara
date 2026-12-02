package io.github.kevinkowalczyk.adventara.quest.domain.model;

import java.util.Objects;

/**
 * Items of a definition in {@code rewards.yml}.
 *
 * @param itemId normalized id of the reward item definition
 * @param amount number of items
 */
public record ItemReward(String itemId, int amount) implements Reward {

    public ItemReward {
        Objects.requireNonNull(itemId, "itemId");
        if (amount < 1) {
            throw new IllegalArgumentException("Reward amount must be positive");
        }
    }

    @Override
    public String name() {
        return itemId;
    }
}
