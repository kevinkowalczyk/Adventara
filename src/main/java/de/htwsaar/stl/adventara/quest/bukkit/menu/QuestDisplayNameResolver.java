package de.htwsaar.stl.adventara.quest.bukkit.menu;

import de.htwsaar.stl.adventara.GuiTextFormat;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.objective.Objective;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.CompletedQuestRequirement;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.Requirement;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.SkillLevelRequirement;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Resolves domain quest values into player-facing menu text. */
@Component
@RequiredArgsConstructor
public class QuestDisplayNameResolver {

    private final QuestService questService;

    public String resolveRequirement(Requirement requirement) {
        return switch (requirement) {
            case CompletedQuestRequirement completedQuest -> "Quest: " + resolveKey(completedQuest.quest());
            case SkillLevelRequirement skillLevel -> GuiTextFormat.formatEnumName(skillLevel.skill().name())
                    + " Level: " + skillLevel.level();
            case TalkToNpcRequirement talkToNpc -> talkToNpc.npc();
        };
    }

    public String resolveObjective(String questKey, String objectiveKey) {
        return questService.getQuest(questKey)
                .getObjectives()
                .stream()
                .filter(o -> o.getKey().equals(objectiveKey))
                .findFirst()
                .map(Objective::getTitle)
                .orElse(objectiveKey);
    }

    public String resolveKey(String questKey) {
        return Optional.ofNullable(questService.getQuest(questKey))
                .map(Quest::getName)
                .orElse(questKey);
    }
}
