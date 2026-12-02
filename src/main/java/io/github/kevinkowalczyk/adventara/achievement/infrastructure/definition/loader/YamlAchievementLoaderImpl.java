package io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.loader;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.Achievement;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.loader.exceptions.AchievementException;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.mapper.AchievementConfigMapper;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.parser.AchievementParser;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.validator.AchievementConfigValidator;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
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
        Path file = dataFolderPath.resolve("achievements.yml");

        try (InputStream inputStream = Files.newInputStream(file)) {
            var config = parser.parse(inputStream);
            validator.validate(config);
            return mapper.map(config);

        } catch (IOException e) {
            throw new AchievementException("Could not load achievements.yml", e);
        }
    }

    @Override
    public Optional<Achievement> loadAchievement(String achievementId) {
        return Optional.ofNullable(loadAllAchievements().get(achievementId));
    }
}
