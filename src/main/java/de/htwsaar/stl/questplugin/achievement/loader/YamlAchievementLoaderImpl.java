package de.htwsaar.stl.questplugin.achievement.loader;

import de.htwsaar.stl.questplugin.achievement.model.Achievement;
import de.htwsaar.stl.questplugin.achievement.model.AchievementType;
import de.htwsaar.stl.questplugin.achievement.parser.AchievementParser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class YamlAchievementLoaderImpl implements AchievementLoader {

    private final AchievementParser parser;
    private final Path dataFolderPath;

    @Override
    public Collection<Achievement> loadAllAchievements() {

        Path file = dataFolderPath.resolve("achievements.yml");

        try (InputStream inputStream =
                     Files.newInputStream(file)) {

            Map<AchievementType, Achievement> achievements =
                    parser.parse(inputStream);

            return achievements.values();

        } catch (IOException e) {
            throw new RuntimeException(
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
            throw new RuntimeException(
                    "Could not load achievements.yml",
                    e
            );
        }
    }
}