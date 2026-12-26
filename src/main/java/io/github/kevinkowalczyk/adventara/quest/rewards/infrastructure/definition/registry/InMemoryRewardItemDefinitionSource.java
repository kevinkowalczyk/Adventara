package io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.registry;

import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.outbound.RewardItemDefinitionSource;
import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItem;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.config.RewardFileConfig;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.exception.RewardDefinitionException;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.loader.RewardsLoader;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.mapper.RewardItemMapper;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.validator.RewardDefinitionValidator;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.validator.RewardValidationResult;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/** Loads and validates {@code rewards.yml} once; invalid definitions stop the plugin start. */
@Slf4j
@Component
public class InMemoryRewardItemDefinitionSource implements RewardItemDefinitionSource {

    private final Map<String, RewardItem> items;

    public InMemoryRewardItemDefinitionSource(
            RewardsLoader loader,
            RewardDefinitionValidator validator,
            RewardItemMapper mapper
    ) {
        RewardFileConfig config = load(loader);

        List<RewardValidationResult> errors = validator.validate(config);
        if (!errors.isEmpty()) {
            errors.forEach(error -> log.error("Reward validation error: {}", error));
            throw new RewardDefinitionException("Reward validation failed:" + System.lineSeparator()
                    + errors.stream().map(Object::toString).collect(Collectors.joining(System.lineSeparator())));
        }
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
