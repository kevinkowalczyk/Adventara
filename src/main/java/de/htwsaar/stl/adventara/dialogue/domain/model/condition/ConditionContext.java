package de.htwsaar.stl.adventara.dialogue.domain.model.condition;

import de.htwsaar.stl.adventara.encounters.domain.model.EncounterStatus;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public record ConditionContext(
        Map<String, QuestStatus> questStatuses,
        List<Skill> skills,
        Map<String, EncounterStatus> encounterStatuses
) {
    public ConditionContext {
        questStatuses = Map.copyOf(Objects.requireNonNull(questStatuses));
        skills = List.copyOf(Objects.requireNonNull(skills));
        encounterStatuses = Map.copyOf(Objects.requireNonNull(encounterStatuses));
    }
}
