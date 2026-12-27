package io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.registry;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.outbound.RewardItemDefinitionSource;
import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItem;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.config.RewardFileConfig;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.exception.RewardDefinitionException;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.loader.RewardsLoader;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.mapper.RewardItemMapper;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.validator.RewardDefinitionValidator;
import java.io.IOException;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Loads and validates {@code rewards.yml} once; invalid definitions stop the plugin start. */
@Component
public class InMemoryRewardItemDefinitionSource implements RewardItemDefinitionSource {

    private final Map<String, RewardItem> items;

    public InMemoryRewardItemDefinitionSource(
            RewardsLoader loader,
            RewardDefinitionValidator validator,
            RewardItemMapper mapper
    ) {
        RewardFileConfig config = load(loader);

        ConfigProblems problems = new ConfigProblems();
        validator.validate(config, problems.in("rewards.yml"));
        problems.throwIfAny("Reward validation failed");
        items = config.getRewards() == null
                ? Map.of()
                : config.getRewards().entrySet().stream()
                .map(entry -> mapper.map(entry.getKey(), entry.getValue()))
                .collect(Collectors.toUnmodifiableMap(RewardItem::id, Function.identity()));
    }

    @Override
    public Map<String, RewardItem> getAll() {
        return items;
    }

    private static RewardFileConfig load(RewardsLoader loader) {
        try {
            return loader.load();
        } catch (IOException exception) {
            throw new RewardDefinitionException("Could not read rewards.yml", exception);
        }
    }
}
