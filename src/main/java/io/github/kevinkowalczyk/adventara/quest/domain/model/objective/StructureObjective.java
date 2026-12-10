package io.github.kevinkowalczyk.adventara.quest.domain.model.objective;

import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import java.util.Objects;

/** A validated objective for discovering one structure type. */
public record StructureObjective(ObjectiveKey key, String title, StructureType target, int amount)
        implements Objective {

    public StructureObjective {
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
