package io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillSnapshot;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Immutable player-state values used while evaluating dialogue availability and choices. */
public record ConditionContext(
        Map<QuestId, QuestStatus> questStatuses,
        List<SkillSnapshot> skills,
        Map<EncounterId, EncounterStatus> encounterStatuses
) {
    public ConditionContext {
        questStatuses = Map.copyOf(Objects.requireNonNull(questStatuses));
        skills = List.copyOf(Objects.requireNonNull(skills));
        encounterStatuses = Map.copyOf(Objects.requireNonNull(encounterStatuses));
    }
}
