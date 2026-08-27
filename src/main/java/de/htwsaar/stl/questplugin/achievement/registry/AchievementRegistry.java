package de.htwsaar.stl.questplugin.achievement.registry;

import de.htwsaar.stl.questplugin.achievement.model.Achievement;
import de.htwsaar.stl.questplugin.achievement.model.AchievementType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Component
public class AchievementRegistry {

    private final Map<AchievementType, Achievement> achievements;

    public AchievementRegistry(Map<AchievementType, Achievement> achievements) {
        this.achievements = achievements;

        log.info(
                "Loaded {} achievements into registry",
                this.achievements.size()
        );
    }

    public Optional<Achievement> getAchievement(AchievementType achievementType) {
        return Optional.ofNullable(
                achievements.get(achievementType)
        );
    }

    public Collection<Achievement> getAllAchievements() {
        return achievements.values();
    }
}