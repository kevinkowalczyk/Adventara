package io.github.kevinkowalczyk.adventara.quest.domain.progress.model;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.milestone.QuestProgressMileStone;

import java.util.Map;

public record ProgressSnapshot(Map<ObjectiveKey, Integer> progress, Map<ObjectiveKey, QuestProgressMileStone> milestones) {
}
