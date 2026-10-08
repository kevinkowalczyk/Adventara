package de.htwsaar.stl.adventara.dialogue.domain.model.condition;

import de.htwsaar.stl.adventara.encounters.domain.model.EncounterStatus;
import java.util.Objects;

/** Matches a cached encounter outcome; absent data never satisfies the condition. */
public record EncounterCondition(String encounter, EncounterStatus status) implements Condition {
    public EncounterCondition {
        Objects.requireNonNull(encounter, "encounter");
        Objects.requireNonNull(status, "status");
    }

    @Override
    public boolean isMet(ConditionContext context) {
        return context.encounterStatuses().get(encounter) == status;
    }
}
