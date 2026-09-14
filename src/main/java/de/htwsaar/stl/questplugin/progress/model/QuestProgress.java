package de.htwsaar.stl.questplugin.progress.model;

import de.htwsaar.stl.questplugin.progress.milestone.QuestProgressMileStone;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;
import de.htwsaar.stl.questplugin.quest.model.Objective;
import lombok.RequiredArgsConstructor;

import java.util.*;

@RequiredArgsConstructor
public class QuestProgress {

    // Objective Title -> current Progress.
    private final Map<String, Integer> progress;

    // Objective Title -> Milestone
    private final Map<String, QuestProgressMileStone> milestones;

    public synchronized int getProgress(String objectiveTitle) {
        return progress.getOrDefault(objectiveTitle, 0);
    }

    public synchronized boolean registerProgress(QuestTargetType target, List<Objective> objectives) {
        boolean changed = false;

        for (Objective objective : objectives) {

            if (objective.getTarget() != target) {
                continue;
            }

            if (getProgress(objective.getTitle()) >= objective.getAmount()) {
                continue;
            }

            progress.merge(objective.getTitle(), 1, Integer::sum);
            changed = true;
        }

        return changed;
    }

    public Map<String, Integer> asMap() {
        return Map.copyOf(progress);
    }

    public synchronized boolean isCompleted(List<Objective> objectives) {
        return objectives.stream()
                .allMatch(o -> getProgress(o.getTitle()) >= o.getAmount());
    }

    public synchronized boolean isDone(Objective objective) {
        return getProgress(objective.getTitle()) >= objective.getAmount();
    }

    public synchronized void updateMilestone(String objectiveTitle,  QuestProgressMileStone milestone) {
        QuestProgressMileStone current = milestones.
                getOrDefault(objectiveTitle, QuestProgressMileStone.NONE);

        if (milestone.getPercentage() > current.getPercentage()) {
            milestones.put(objectiveTitle, milestone);
        }
    }

    public synchronized QuestProgressMileStone getMilestone(String objectiveTitle) {
        return milestones.getOrDefault(objectiveTitle,  QuestProgressMileStone.NONE);
    }

    public synchronized boolean hasReachedMilestone(String objectiveTitle, QuestProgressMileStone milestone) {
        return getMilestone(objectiveTitle).getPercentage() >= milestone.getPercentage();
    }

    public synchronized ProgressSnapshot snapshot() {
        return new ProgressSnapshot(
                Map.copyOf(progress),
                Map.copyOf(milestones)
        );
    }

    public static Map<String, Integer> asMapOrEmpty(QuestProgress progress) {
        return progress != null ? progress.asMap() : Collections.emptyMap();
    }
}