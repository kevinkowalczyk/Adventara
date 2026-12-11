package io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import java.util.Objects;

/** Matches a cached encounter outcome; absent data never satisfies the condition. */
public record EncounterCondition(EncounterId encounter, EncounterStatus status) implements Condition {
    public EncounterCondition {
        Objects.requireNonNull(encounter, "encounter");
        Objects.requireNonNull(status, "status");
    }

    @Override
    public boolean isMet(ConditionContext context) {
        return context.encounterStatuses().get(encounter) == status;
    }
}
