package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.RewardType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Availability;
import io.github.kevinkowalczyk.adventara.quest.domain.model.BuiltInReward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.ItemReward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Reward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.CompletedQuestRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.Requirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.SkillLevelRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.RequiresConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.RewardsConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.StartConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.StartType;
import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItem;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Builds a domain quest only after its entire YAML configuration has passed validation. */
@Component
@RequiredArgsConstructor
public class QuestMapper {

    private final ObjectiveFactory objectiveFactory;

    public Quest map(QuestConfig config) {
        StartConfig start = config.getStart();
        StartType startType = start == null || start.getType() == null ? StartType.JOURNAL : start.getType();
        return Quest.builder()
                .id(QuestId.of(config.getId()))
                .name(config.getName())
                .method(startType == StartType.DIALOGUE ? Availability.DIALOGUE : Availability.DEFAULT)
                .description(config.getDescription())
                .questType(config.getCategory() != null
                        ? config.getCategory()
                        : config.objectiveCategories().iterator().next())
                .deprecated(config.isDeprecated())
                .rewards(rewards(config.getRewards()))
                .objectives(config.getObjectives().entrySet()
                        .stream()
                        .map(entry -> objectiveFactory.create(entry.getKey(), entry.getValue()))
                        .toList())
                .requirements(requirements(config.getRequires(), startType, start))
                .build();
    }

    /** Quests first, then the NPC to talk to, then skills. */
    private static List<Requirement> requirements(RequiresConfig requires, StartType startType, StartConfig start) {
        List<Requirement> requirements = new ArrayList<>();
        if (requires != null && requires.getQuests() != null) {
            requires.getQuests().forEach(quest ->
                    requirements.add(new CompletedQuestRequirement(QuestId.of(quest))));
        }
        if (startType == StartType.NPC) {
            requirements.add(new TalkToNpcRequirement(NpcId.of(start.getNpc())));
        }
        if (requires != null && requires.getSkills() != null) {
            requires.getSkills().forEach((skill, level) ->
                    requirements.add(new SkillLevelRequirement(skill, level)));
        }
        return requirements;
    }

    /** Items first, then money, then skill experience. */
    private static List<Reward> rewards(RewardsConfig config) {
        List<Reward> rewards = new ArrayList<>();
        if (config.getItems() != null) {
            config.getItems().forEach((id, amount) ->
                    rewards.add(new ItemReward(RewardItem.normalizeId(id), amount)));
        }
        if (config.getMoney() != null) {
            rewards.add(new BuiltInReward(RewardType.MONEY, config.getMoney()));
        }
        if (config.getSkillXp() != null) {
            config.getSkillXp().forEach((skill, amount) ->
                    rewards.add(new BuiltInReward(RewardType.valueOf("SKILL_XP_" + skill.name()), amount)));
        }
        return rewards;
    }
}
