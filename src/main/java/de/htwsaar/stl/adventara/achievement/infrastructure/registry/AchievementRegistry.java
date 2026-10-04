package de.htwsaar.stl.adventara.achievement.infrastructure.registry;

import de.htwsaar.stl.adventara.achievement.domain.model.Achievement;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Component
public class AchievementRegistry {

    private final Map<String, Achievement> achievements;

    public AchievementRegistry(Map<String, Achievement> achievements) {
        this.achievements = achievements;

        log.info(
                "Loaded {} achievements into registry",
                this.achievements.size()
        );
    }

    public Optional<Achievement> getAchievement(String achievementId) {
        return Optional.ofNullable(
                achievements.get(achievementId)
        );
    }

    public java.util.Set<String> getIds() { return achievements.keySet(); }

    public Collection<Achievement> getAllAchievements() {
        return achievements.values();
    }
}