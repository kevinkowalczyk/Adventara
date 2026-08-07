package de.htwsaar.stl.questplugin.progress.milestone;

import java.util.Optional;

public interface ProgressMileStoneChecker {

    Optional<QuestProgressMileStone> check(int currentProgress, int requiredProgress);
}
