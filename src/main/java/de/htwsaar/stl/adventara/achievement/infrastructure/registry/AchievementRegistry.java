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
        java.util.Comparator<Map.Entry<String, Achievement>> ordering = java.util.Comparator
                .comparing((Map.Entry<String, Achievement> entry) -> entry.getValue().getCategory())
                .thenComparingInt(entry -> entry.getValue().getSortOrder())
                .thenComparing(entry -> entry.getValue().getRank())
                .thenComparing(entry -> entry.getValue().getTitle())
                .thenComparing(Map.Entry::getKey);
        Map<String, Achievement> ordered = new java.util.LinkedHashMap<>();
        achievements.entrySet().stream().sorted(ordering).forEach(entry -> ordered.put(entry.getKey(), entry.getValue()));
        this.achievements = java.util.Collections.unmodifiableMap(ordered);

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