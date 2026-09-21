package de.htwsaar.stl.questplugin.progress.model;

import de.htwsaar.stl.questplugin.progress.milestone.QuestProgressMileStone;

import java.util.Map;

public record ProgressSnapshot(Map<String, Integer> progress, Map<String, QuestProgressMileStone> milestones) {
}