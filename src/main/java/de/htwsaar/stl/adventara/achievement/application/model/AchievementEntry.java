package de.htwsaar.stl.adventara.achievement.application.model;

import de.htwsaar.stl.adventara.achievement.domain.model.definition.Achievement;
import java.time.Instant;
import java.util.List;

/** Consistent display data; satisfying a threshold is distinct from a stored unlock. */
public record AchievementEntry(
        String achievementId,
        Achievement achievement,
        int progress,
        boolean prerequisitesMet,
        Instant unlockedAt,
        List<String> prerequisiteTitles
) {

    public AchievementEntry {
        prerequisiteTitles = List.copyOf(prerequisiteTitles);
    }

    public AchievementEntry(String achievementId, Achievement achievement, int progress,
            boolean prerequisitesMet, Instant unlockedAt) {
        this(achievementId, achievement, progress, prerequisitesMet, unlockedAt,
                achievement.prerequisites().stream().sorted().toList());
    }

    public AchievementDisplayStatus status() {
        if (completed()) {
            return AchievementDisplayStatus.UNLOCKED;
        }

        return prerequisitesMet
                ? AchievementDisplayStatus.LOCKED
                : AchievementDisplayStatus.BLOCKED;
    }

    public boolean completed() {
        return unlockedAt != null;
    }

    public int displayProgress() {
        return Math.clamp(progress, 0, achievement.requirement().requiredProgress());
    }

    public double progressRatio() {
        return (double) displayProgress() / achievement.requirement().requiredProgress();
    }
}
