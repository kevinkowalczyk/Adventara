package de.htwsaar.stl.adventara.quest.infrastructure.definition.parser;

import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.Reward;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.config.QuestConfig;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.config.RewardConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Builds a domain quest only after its entire YAML configuration has passed validation. */
@Component
@RequiredArgsConstructor
public class QuestMapper {

    private final ObjectiveFactory objectiveFactory;
    private final RequirementFactory requirementFactory;

    public Quest map(QuestConfig config) {
        Quest quest = mapQuest(config);

        quest.setRewards(config.getRewards()
                .stream()
                .map(this::mapReward)
                .toList());

        quest.setObjectives(config.getObjectives()
                .stream()
                .map(objectiveFactory::create)
                .toList());

        quest.setRequirements(config.getRequirements() == null
                ? java.util.List.of()
                : config.getRequirements().stream().map(requirementFactory::create).toList());

        return quest;
    }

    private Reward mapReward(RewardConfig config) {
        Reward reward = new Reward();
        reward.setName(config.getName());
        reward.setAmount(config.getAmount());
        return reward;
    }

    private Quest mapQuest(QuestConfig config) {
        Quest quest = new Quest();
        quest.setId(config.getId());
        quest.setName(config.getName());
        quest.setMethod(config.getMethod());
        quest.setDescription(config.getDescription());
        quest.setQuestType(config.getQuestType());
        quest.setDeprecated(config.isDeprecated());
        return quest;
    }
}
