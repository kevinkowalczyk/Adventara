package de.htwsaar.stl.questplugin.minecraft.questmenu;

import de.htwsaar.stl.questplugin.GuiTextFormat;
import de.htwsaar.stl.questplugin.quest.model.Objective;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.Requirement;
import de.htwsaar.stl.questplugin.quest.service.QuestService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Resolves domain quest values into player-facing menu text. */
@Component
@RequiredArgsConstructor
public class QuestDisplayNameResolver {

    private final QuestService questService;

    public String resolveRequirement(Requirement requirement) {
        return switch (requirement.getType()) {
            case QUEST -> "Quest: " + resolveKey(requirement.getQuest());
            case SKILL -> GuiTextFormat.formatEnumName(requirement.getSkill().name())
                    + " Level: " + requirement.getLevel();
            case TALK_TO_NPC -> requirement.getNpc();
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
