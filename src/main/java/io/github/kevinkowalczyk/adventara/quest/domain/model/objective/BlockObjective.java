package io.github.kevinkowalczyk.adventara.quest.domain.model.objective;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import java.util.Objects;

/** A validated objective matching an exact platform-independent block key. */
public record BlockObjective(ObjectiveKey key, String title, BlockKey target, int amount)
        implements Objective {

    public BlockObjective {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(target, "target");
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
