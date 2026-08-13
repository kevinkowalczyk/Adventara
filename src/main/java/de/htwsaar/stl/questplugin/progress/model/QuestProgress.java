package de.htwsaar.stl.questplugin.progress.model;

import de.htwsaar.stl.questplugin.progress.milestone.QuestProgressMileStone;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;
import de.htwsaar.stl.questplugin.quest.model.Objective;
import lombok.RequiredArgsConstructor;

import java.util.*;

@RequiredArgsConstructor
public class QuestProgress {

    // Objective Title mapped to its current Progress.
    private final Map<String, Integer> progress;

    // Objective Title -> Milestone
    private final Map<String, QuestProgressMileStone> milestones;

    // Gets current Progress for objective title.
    public int getProgress(String objectiveTitle) {
        return progress.getOrDefault(objectiveTitle, 0);
    }

    public boolean registerProgress(QuestTargetType target, List<Objective> objectives) {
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

    public boolean isCompleted(List<Objective> objectives) {
        return objectives.stream()
                .allMatch(o -> getProgress(o.getTitle()) >= o.getAmount());
    }

    public boolean isDone(Objective objective) {
        return getProgress(objective.getTitle()) >= objective.getAmount();
    }

    public void updateMilestone(String objectiveTitle,  QuestProgressMileStone milestone) {
        QuestProgressMileStone current = milestones.
                getOrDefault(objectiveTitle, QuestProgressMileStone.NONE);

        if (milestone.getPercentage() > current.getPercentage()) {
            milestones.put(objectiveTitle, milestone);
        }
    }

    public QuestProgressMileStone getMilestone(String objectiveTitle) {
        return milestones.getOrDefault(objectiveTitle,  QuestProgressMileStone.NONE);
    }

    public boolean hasReachedMilestone(String objectiveTitle, QuestProgressMileStone milestone) {
        return getMilestone(objectiveTitle).getPercentage() >= milestone.getPercentage();
    }
}