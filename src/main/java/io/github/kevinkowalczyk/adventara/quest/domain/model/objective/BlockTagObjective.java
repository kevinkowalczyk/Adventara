package io.github.kevinkowalczyk.adventara.quest.domain.model.objective;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import java.util.Objects;

/** A validated objective for blocks belonging to one platform tag. */
public record BlockTagObjective(ObjectiveKey key, String title, BlockTagKey tag, int amount)
        implements Objective {

    public BlockTagObjective {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(tag, "tag");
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
