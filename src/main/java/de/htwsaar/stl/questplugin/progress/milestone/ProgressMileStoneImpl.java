package de.htwsaar.stl.questplugin.progress.milestone;

import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class ProgressMileStoneImpl implements ProgressMileStoneChecker {

    @Override
    public Optional<QuestProgressMileStone> check(int currentProgress, int requiredProgress) {
        int percentage = (currentProgress * 100) / requiredProgress;

        if (percentage >= 100) {
            return Optional.of(QuestProgressMileStone.DONE);
        }

        if (percentage >= 75) {
            return Optional.of(QuestProgressMileStone.THREE_QUARTERS);
        }

        if (percentage >= 50) {
            return Optional.of(QuestProgressMileStone.HALF);
        }

        if (percentage >= 25) {
            return Optional.of(QuestProgressMileStone.QUARTER);
        }

        return Optional.empty();
    }
}