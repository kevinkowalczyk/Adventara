package io.github.kevinkowalczyk.adventara.questui.bukkit.menu;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.GuiTextFormat;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.CompletedQuestRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.Requirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.SkillLevelRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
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
            case TalkToNpcRequirement talkToNpc -> talkToNpc.npcId().value();
        };
    }

    public String resolveObjective(QuestId questId, ObjectiveKey objectiveKey) {
        return questCatalog.getQuest(questId).stream()
                .flatMap(quest -> quest.objectives().stream())
                .filter(o -> o.getKey().equals(objectiveKey))
                .findFirst()
                .map(Objective::getTitle)
                .orElse(objectiveKey.value());
    }

    public String resolveKey(QuestId questId) {
        return questCatalog.getQuest(questId)
                .map(Quest::name)
                .orElse(questId.value());
    }
}
