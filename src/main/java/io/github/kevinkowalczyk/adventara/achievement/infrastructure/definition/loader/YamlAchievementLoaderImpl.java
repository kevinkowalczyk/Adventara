package io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.loader;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.Achievement;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.config.AchievementFileConfig;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.loader.exceptions.AchievementException;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.mapper.AchievementConfigMapper;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.parser.AchievementParser;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.validator.AchievementConfigValidator;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.YamlDefinitionFile;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class YamlAchievementLoaderImpl implements AchievementLoader {
    private final AchievementParser parser;
    private final AchievementConfigValidator validator;
    private final AchievementConfigMapper mapper;
    private final Path dataFolderPath;

    @Override
    public Map<String, Achievement> loadAllAchievements() {
        try {
            return new YamlDefinitionFile(dataFolderPath.resolve("achievements.yml"), "achievement")
                    .load(parser::parse, YamlAchievementLoaderImpl::isEmpty)
                    .map(this::validateAndMap)
                    .orElseGet(Map::of);
        } catch (IOException e) {
            throw new AchievementException("Could not load achievements.yml", e);
        }
    }

    @Override
    public Optional<Achievement> loadAchievement(String achievementId) {
        return Optional.ofNullable(loadAllAchievements().get(achievementId));
    }

    private Map<String, Achievement> validateAndMap(AchievementFileConfig config) {
        ConfigProblems problems = new ConfigProblems();
        validator.validate(config, problems.in("achievements.yml"));
        problems.throwIfAny("Achievement validation failed");
        return mapper.map(config);
    }

    private static boolean isEmpty(AchievementFileConfig config) {
        return config.getAchievements() == null || config.getAchievements().isEmpty();
    }
}
