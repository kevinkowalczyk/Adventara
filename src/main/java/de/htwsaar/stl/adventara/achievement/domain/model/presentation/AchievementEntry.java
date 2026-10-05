package de.htwsaar.stl.adventara.achievement.domain.model.presentation;

import de.htwsaar.stl.adventara.achievement.domain.model.definition.Achievement;
import java.time.Instant;

/** Consistent display data; satisfying a threshold is distinct from a stored unlock. */
public record AchievementEntry(
        String achievementId,
        Achievement achievement,
        int progress,
        boolean prerequisitesMet,
        Instant unlockedAt
) {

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
        return Math.clamp(progress, 0, achievement.getRequirement().requiredProgress());
    }

    public double progressRatio() {
        return (double) displayProgress() / achievement.getRequirement().requiredProgress();
    }
}
