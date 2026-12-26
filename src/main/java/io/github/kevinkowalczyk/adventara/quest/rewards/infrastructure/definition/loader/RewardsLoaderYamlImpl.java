package io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.loader;

import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.config.RewardFileConfig;
import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.parser.RewardsParser;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.YamlDefinitionFile;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RewardsLoaderYamlImpl implements RewardsLoader {

    private final RewardsParser parser;
    private final RewardsFile rewardsFile;

    @Override
    public RewardFileConfig load() throws IOException {
        return new YamlDefinitionFile(rewardsFile.path(), "reward")
                .load(parser::parse, config -> config.getRewards() == null || config.getRewards().isEmpty())
                .orElseGet(RewardFileConfig::new);
    }
}
