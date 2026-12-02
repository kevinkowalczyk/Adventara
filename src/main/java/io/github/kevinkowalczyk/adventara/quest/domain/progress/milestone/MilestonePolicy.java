package io.github.kevinkowalczyk.adventara.quest.domain.progress.milestone;

import java.util.Optional;

/**
 * Decides which progress milestone an objective has reached. Short objectives skip intermediate
 * milestones so players are not notified for almost every step. Pure and thread-safe.
 */
public final class MilestonePolicy {

    private static final int MIN_STEPS_FOR_QUARTER_MILESTONES = 20;
    private static final int MIN_STEPS_FOR_HALF_MILESTONE = 8;

    private MilestonePolicy() {
    }

    /**
     * @param currentProgress current objective count
     * @param requiredProgress positive required objective count
     * @return the highest milestone reached, or empty below the first applicable milestone
     */
    public static Optional<QuestProgressMileStone> reached(int currentProgress, int requiredProgress) {
        int percentage = (currentProgress * 100) / requiredProgress;

        if (percentage >= 100) {
            return Optional.of(QuestProgressMileStone.DONE);
        }

        if (percentage >= 75 && showsQuarterMilestones(requiredProgress)) {
            return Optional.of(QuestProgressMileStone.THREE_QUARTERS);
        }

        if (percentage >= 50 && showsHalfMilestone(requiredProgress)) {
            return Optional.of(QuestProgressMileStone.HALF);
        }

        if (percentage >= 25 && showsQuarterMilestones(requiredProgress)) {
            return Optional.of(QuestProgressMileStone.QUARTER);
        }

        return Optional.empty();
    }

    private static boolean showsHalfMilestone(int requiredProgress) {
        return requiredProgress >= MIN_STEPS_FOR_HALF_MILESTONE;
    }

    private static boolean showsQuarterMilestones(int requiredProgress) {
        return requiredProgress >= MIN_STEPS_FOR_QUARTER_MILESTONES;
    }
}
