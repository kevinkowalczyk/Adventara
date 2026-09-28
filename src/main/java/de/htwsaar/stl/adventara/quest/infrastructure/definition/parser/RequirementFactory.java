package de.htwsaar.stl.adventara.quest.infrastructure.definition.parser;

import de.htwsaar.stl.adventara.quest.domain.model.requirement.CompletedQuestRequirement;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.Requirement;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.SkillLevelRequirement;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.config.RequirementConfig;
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
