package io.github.kevinkowalczyk.adventara.quest.domain.model.objective;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import java.util.Objects;

/** An objective completed by winning a configured encounter once while the quest is active. */
public record EncounterObjective(ObjectiveKey key, String title, EncounterId encounterId, int amount)
        implements Objective {

    public EncounterObjective(ObjectiveKey key, String title, EncounterId encounterId) {
        this(key, title, encounterId, 1);
    }

    public EncounterObjective {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(encounterId, "encounterId");
        if (amount != 1) {
            throw new IllegalArgumentException("amount must be 1");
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
