package io.github.kevinkowalczyk.adventara.quest.domain.model.objective;

import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import java.util.Objects;

/** A validated objective completed by crafting a specific item type. */
public record CraftItemObjective(ObjectiveKey key, String title, ItemKey item, int amount)
        implements Objective {

    public CraftItemObjective {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(item, "item");
        if (amount < 1) {
            throw new IllegalArgumentException("amount must be positive");
        }
    }

    @Override
    public ObjectiveKey getKey() {
        return key;
    }

    @Override
    public String getTitle() {
        return title;
    }

    @Override
    public int getAmount() {
        return amount;
    }
}
