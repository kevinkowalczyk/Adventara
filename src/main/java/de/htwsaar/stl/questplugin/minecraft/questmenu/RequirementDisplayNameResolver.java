package de.htwsaar.stl.questplugin.minecraft.questmenu;

import de.htwsaar.stl.questplugin.GuiTextFormat;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.Requirement;
import de.htwsaar.stl.questplugin.quest.service.QuestService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Resolves domain requirement values into player-facing menu text. */
@Component
@RequiredArgsConstructor
public class RequirementDisplayNameResolver {

    private final QuestService questService;

    public String resolve(Requirement requirement) {
        return switch (requirement.getType()) {
            case QUEST -> "Quest: " + resolveQuestName(requirement.getQuest());
            case SKILL -> GuiTextFormat.formatEnumName(requirement.getSkill().name())
                    + " Level: " + requirement.getLevel();
            case TALK_TO_NPC -> requirement.getNpc();
        };
    }

    private String resolveQuestName(String questKey) {
        return Optional.ofNullable(questService.getQuest(questKey))
                .map(Quest::getName)
                .orElse(questKey);
    }
}
