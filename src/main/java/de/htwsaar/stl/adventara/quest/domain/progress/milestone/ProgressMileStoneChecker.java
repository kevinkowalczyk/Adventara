package de.htwsaar.stl.adventara.quest.domain.progress.milestone;

import java.util.Optional;

public interface ProgressMileStoneChecker {

    Optional<QuestProgressMileStone> check(int currentProgress, int requiredProgress);
}
