package de.htwsaar.stl.questplugin.achievement.loader;

import de.htwsaar.stl.questplugin.achievement.model.Achievement;
import de.htwsaar.stl.questplugin.achievement.model.AchievementType;
import de.htwsaar.stl.questplugin.achievement.parser.AchievementParser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class YamlAchievementLoaderImpl implements AchievementLoader {

    private final AchievementParser parser;

    @Override
    //gibt alle Achievement Objekte zurück
    public Collection<Achievement> loadAllAchievements() {

        // öffnet achievements.yml und erzeugt ein inputstream und reicht es an parser weiter
        try (InputStream inputStream =
                     getClass().getClassLoader().getResourceAsStream("achievements.yml")) {

            if (inputStream == null) {
                throw new RuntimeException("Achievements file not found");
            }

            Map<AchievementType, Achievement> achievements = parser.parse(inputStream);
            return achievements.values();

        } catch (IOException e) {
            throw new RuntimeException("Could not load achievements.yml", e);
        }

    }

    @Override
    // gibt ein bestimmtes Achievement obj zurück
    public Optional<Achievement> loadAchievement(AchievementType achievementType) {

        try (InputStream inputStream =
                     getClass().getClassLoader().getResourceAsStream("achievements.yml")) {

            if (inputStream == null) {
                throw new RuntimeException("Achievements file not found");
            }

            Map<AchievementType, Achievement> achievements = parser.parse(inputStream);
            return Optional.ofNullable(achievements.get(achievementType));

        } catch (IOException e) {
            throw new RuntimeException("Could not load achievements.yml", e);
        }
    }
}



