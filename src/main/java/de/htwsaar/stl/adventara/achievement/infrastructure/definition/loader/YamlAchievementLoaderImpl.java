package de.htwsaar.stl.adventara.achievement.infrastructure.definition.loader;

import de.htwsaar.stl.adventara.achievement.domain.model.Achievement;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementType;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.loader.exceptions.AchievementException;
import de.htwsaar.stl.adventara.achievement.infrastructure.definition.parser.AchievementParser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class YamlAchievementLoaderImpl implements AchievementLoader {

    private final AchievementParser parser;
    private final Path dataFolderPath;

    @Override
    public Map<AchievementType, Achievement> loadAllAchievements() {

        Path file = dataFolderPath.resolve("achievements.yml");

        try (InputStream inputStream =
                     Files.newInputStream(file)) {

            return parser.parse(inputStream);

        } catch (IOException e) {
            throw new AchievementException(
                    "Could not load achievements.yml",
                    e
            );
        }
    }

    @Override
    public Optional<Achievement> loadAchievement(AchievementType achievementType) {

        Path file = dataFolderPath.resolve("achievements.yml");

        try (InputStream inputStream =
                     Files.newInputStream(file)) {

            Map<AchievementType, Achievement> achievements =
                    parser.parse(inputStream);

            return Optional.ofNullable(
                    achievements.get(achievementType)
            );

        } catch (IOException e) {
            throw new AchievementException(
                    "Could not load achievements.yml",
                    e
            );
        }
    }
}