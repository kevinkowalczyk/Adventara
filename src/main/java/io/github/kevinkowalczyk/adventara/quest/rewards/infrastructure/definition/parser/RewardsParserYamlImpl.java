package io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.parser;

import io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.definition.config.RewardFileConfig;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.YamlDefinitionParser;
import org.springframework.stereotype.Component;

import java.io.InputStream;

@Component
public class RewardsParserYamlImpl implements RewardsParser {

    private final YamlDefinitionParser<RewardFileConfig> yaml =
            new YamlDefinitionParser<>(RewardFileConfig.class, "rewards.yml");

    @Override
    public RewardFileConfig parse(InputStream inputStream) {
        return yaml.parse(inputStream).orElseGet(RewardFileConfig::new);
    }
}
