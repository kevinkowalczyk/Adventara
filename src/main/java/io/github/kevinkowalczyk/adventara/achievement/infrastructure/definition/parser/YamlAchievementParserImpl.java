package io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.parser;

import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.config.AchievementFileConfig;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.YamlDefinitionParser;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.Map;

@Component
public class YamlAchievementParserImpl implements AchievementParser {

    private final YamlDefinitionParser<AchievementFileConfig> yaml =
            new YamlDefinitionParser<>(AchievementFileConfig.class, "achievements.yml");

    @Override
    public AchievementFileConfig parse(InputStream inputStream) {
        return yaml.parse(inputStream).orElseGet(() -> {
            AchievementFileConfig empty = new AchievementFileConfig();
            empty.setAchievements(Map.of());
            return empty;
        });
    }
}
