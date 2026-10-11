package de.htwsaar.stl.adventara.quest.bukkit.menu;

import de.htwsaar.stl.adventara.GuiTextFormat;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.objective.Objective;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.CompletedQuestRequirement;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.Requirement;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.SkillLevelRequirement;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestCatalogQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;


/** Resolves domain quest values into player-facing menu text. */
@Component
@RequiredArgsConstructor
public class QuestDisplayNameResolver {

    private final QuestCatalogQuery questCatalog;

    public String resolveRequirement(Requirement requirement) {
        return switch (requirement) {
            case CompletedQuestRequirement completedQuest -> "Quest: " + resolveKey(completedQuest.quest());
            case SkillLevelRequirement skillLevel -> GuiTextFormat.formatEnumName(skillLevel.skill().name())
                    + " Level: " + skillLevel.level();
            case TalkToNpcRequirement talkToNpc -> talkToNpc.npc();
        };
    }

    public String resolveObjective(String questKey, String objectiveKey) {
        return questCatalog.getQuest(questKey).stream()
                .flatMap(quest -> quest.getObjectives().stream())
                .filter(o -> o.getKey().equals(objectiveKey))
                .findFirst()
                .map(Objective::getTitle)
                .orElse(objectiveKey);
    }

    public String resolveKey(String questKey) {
        return questCatalog.getQuest(questKey)
                .map(Quest::getName)
                .orElse(questKey);
    }
}
