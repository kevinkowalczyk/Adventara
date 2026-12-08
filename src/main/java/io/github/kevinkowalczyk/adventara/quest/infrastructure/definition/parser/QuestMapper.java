package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.RewardType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.BuiltInReward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.ItemReward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Reward;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.RewardConfig;
import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItem;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Builds a domain quest only after its entire YAML configuration has passed validation. */
@Component
@RequiredArgsConstructor
public class QuestMapper {

    private final ObjectiveFactory objectiveFactory;
    private final RequirementFactory requirementFactory;

    public Quest map(QuestConfig config) {
        return Quest.builder()
                .id(QuestId.of(config.getId()))
                .name(config.getName())
                .method(config.getMethod())
                .description(config.getDescription())
                .questType(config.getQuestType())
                .deprecated(config.isDeprecated())
                .rewards(config.getRewards()
                        .stream()
                        .map(this::mapReward)
                        .toList())
                .objectives(config.getObjectives()
                        .stream()
                        .map(objectiveFactory::create)
                        .toList())
                .requirements(config.getRequirements() == null
                        ? List.of()
                        : config.getRequirements().stream().map(requirementFactory::create).toList())
                .build();
    }

    private Reward mapReward(RewardConfig config) {
        return RewardType.builtIn(config.getName())
                .<Reward>map(type -> new BuiltInReward(type, config.getAmount()))
                .orElseGet(() -> new ItemReward(RewardItem.normalizeId(config.getName()), config.getAmount()));
    }
}
