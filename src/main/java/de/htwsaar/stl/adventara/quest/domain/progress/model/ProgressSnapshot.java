package de.htwsaar.stl.adventara.quest.domain.progress.model;

import de.htwsaar.stl.adventara.quest.domain.progress.milestone.QuestProgressMileStone;

import java.util.Map;

public record ProgressSnapshot(Map<String, Integer> progress, Map<String, QuestProgressMileStone> milestones) {
}