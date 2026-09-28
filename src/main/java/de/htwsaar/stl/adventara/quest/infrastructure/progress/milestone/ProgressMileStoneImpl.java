package de.htwsaar.stl.adventara.quest.infrastructure.progress.milestone;

import de.htwsaar.stl.adventara.quest.domain.progress.milestone.ProgressMileStoneChecker;
import de.htwsaar.stl.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class ProgressMileStoneImpl implements ProgressMileStoneChecker {

    private static final int MIN_STEPS_FOR_QUARTER_MILESTONES = 20;
    private static final int MIN_STEPS_FOR_HALF_MILESTONE = 8;

    @Override
    public Optional<QuestProgressMileStone> check(int currentProgress, int requiredProgress) {
        int percentage = (currentProgress * 100) / requiredProgress;

        if (percentage >= 100) {
            return Optional.of(QuestProgressMileStone.DONE);
        }

        if (percentage >= 75 && showsQuarterMilestone(requiredProgress)) {
            return Optional.of(QuestProgressMileStone.THREE_QUARTERS);
        }

        if (percentage >= 50 && showsHalfMilestone(requiredProgress)) {
            return Optional.of(QuestProgressMileStone.HALF);
        }

        if (percentage >= 25 && showsQuarterMilestone(requiredProgress)) {
            return Optional.of(QuestProgressMileStone.QUARTER);
        }

        return Optional.empty();
    }

    private boolean showsHalfMilestone(int requiredProgress) {
        return requiredProgress >= MIN_STEPS_FOR_HALF_MILESTONE;
    }

    private boolean showsQuarterMilestone(int requiredProgress) {
        return requiredProgress >= MIN_STEPS_FOR_QUARTER_MILESTONES;
    }
}