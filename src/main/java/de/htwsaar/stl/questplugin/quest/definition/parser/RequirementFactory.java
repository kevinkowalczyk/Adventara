package de.htwsaar.stl.questplugin.quest.definition.parser;

import de.htwsaar.stl.questplugin.quest.definition.config.RequirementConfig;
import de.htwsaar.stl.questplugin.quest.model.requirement.CompletedQuestRequirement;
import de.htwsaar.stl.questplugin.quest.model.requirement.Requirement;
import de.htwsaar.stl.questplugin.quest.model.requirement.SkillLevelRequirement;
import de.htwsaar.stl.questplugin.quest.model.requirement.TalkToNpcRequirement;
import org.springframework.stereotype.Component;

/** Maps a validated YAML requirement to its behavior-bearing domain type. */
@Component
public class RequirementFactory {
    public Requirement create(RequirementConfig config) {
        return switch (config.getType()) {
            case QUEST -> new CompletedQuestRequirement(config.getQuest());
            case SKILL -> new SkillLevelRequirement(config.getSkill(), config.getLevel());
            case TALK_TO_NPC -> new TalkToNpcRequirement(config.getNpc());
        };
    }
}
