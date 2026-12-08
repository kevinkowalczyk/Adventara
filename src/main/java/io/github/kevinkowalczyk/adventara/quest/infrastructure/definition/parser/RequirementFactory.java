package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.CompletedQuestRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.Requirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.SkillLevelRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.RequirementConfig;
import org.springframework.stereotype.Component;

/** Maps a validated YAML requirement to its behavior-bearing domain type. */
@Component
public class RequirementFactory {
    public Requirement create(RequirementConfig config) {
        return switch (config.getType()) {
            case QUEST -> new CompletedQuestRequirement(QuestId.of(config.getQuest()));
            case SKILL -> new SkillLevelRequirement(config.getSkill(), config.getLevel());
            case TALK_TO_NPC -> new TalkToNpcRequirement(NpcId.of(config.getNpc()));
        };
    }
}
