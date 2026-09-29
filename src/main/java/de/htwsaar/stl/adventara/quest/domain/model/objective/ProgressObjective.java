package de.htwsaar.stl.adventara.quest.domain.model.objective;

import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import java.util.Objects;

/** An objective advanced by matching progress events. */
public record ProgressObjective(String key, String title, QuestTargetType target, int amount)
        implements Objective {

    public ProgressObjective {
        Objects.requireNonNull(key);
        Objects.requireNonNull(title);
        Objects.requireNonNull(target);

        if (amount < 1) {
            throw new IllegalArgumentException("amount must be positive");
        }
    }

    @Override public String getKey() {
        return key;
    }

    @Override public String getTitle() {
        return title;
    }

    @Override public int getAmount() {
        return amount;
    }

}
