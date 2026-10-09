package de.htwsaar.stl.adventara.quest.domain.progress.model;

import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import de.htwsaar.stl.adventara.quest.domain.model.WorldPosition;
import de.htwsaar.stl.adventara.quest.domain.model.objective.Objective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.ProgressObjective;
import de.htwsaar.stl.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import lombok.RequiredArgsConstructor;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@RequiredArgsConstructor
public class QuestProgress {

    // Objective Key -> current Progress.
    private final Map<String, Integer> progress;

    // Objective Key -> Milestone
    private final Map<String, QuestProgressMileStone> milestones;

    public synchronized int getProgress(String objectiveKey) {
        return progress.getOrDefault(objectiveKey, 0);
    }

    public synchronized boolean increaseProgress(Objective objective, int amount) {
        if (amount <= 0 || !progress.containsKey(objective.getKey())) {
            return false;
        }

        int current = getProgress(objective.getKey());
        int added = Math.min(amount, objective.getAmount() - current);

        if (added <= 0) {
            return false;
        }

        progress.put(objective.getKey(), current + added);
        return true;
    }

    public synchronized boolean registerProgress(QuestTargetType target, List<Objective> objectives) {
        return registerProgress(target, objectives, null);
    }

    public synchronized boolean registerProgress(
            QuestTargetType target,
            List<Objective> objectives,
            WorldPosition position
    ) {
        boolean changed = false;

        for (Objective objective : objectives) {

            if (!(objective instanceof ProgressObjective progressObjective)) {
                continue;
            }

            if (!progressObjective.matches(target, position)) {
                continue;
            }

            if (getProgress(objective.getKey()) >= objective.getAmount()) {
                continue;
            }

            progress.merge(objective.getKey(), 1, Integer::sum);
            changed = true;
        }

        return changed;
    }

    /**
     * Sets one objective to its required amount.
     *
     * @return {@code true} when the objective progress changed
     */
    public synchronized boolean completeObjective(Objective objective) {
        if (isDone(objective)) {
            return false;
        }

        progress.put(objective.getKey(), objective.getAmount());
        return true;
    }

    public synchronized Map<String, Integer> asMap() {
        return Map.copyOf(progress);
    }

    public synchronized boolean isCompleted(List<Objective> objectives) {
        return objectives.stream()
                .allMatch(o -> getProgress(o.getKey()) >= o.getAmount());
    }

    public synchronized boolean isDone(Objective objective) {
        return getProgress(objective.getKey()) >= objective.getAmount();
    }

    public synchronized void updateMilestone(String objectiveKey,  QuestProgressMileStone milestone) {
        QuestProgressMileStone current = milestones.
                getOrDefault(objectiveKey, QuestProgressMileStone.NONE);

        if (milestone.getPercentage() > current.getPercentage()) {
            milestones.put(objectiveKey, milestone);
        }
    }

    public synchronized QuestProgressMileStone getMilestone(String objectiveKey) {
        return milestones.getOrDefault(objectiveKey,  QuestProgressMileStone.NONE);
    }

    public synchronized boolean hasReachedMilestone(String objectiveKey, QuestProgressMileStone milestone) {
        return getMilestone(objectiveKey).getPercentage() >= milestone.getPercentage();
    }

    public synchronized ProgressSnapshot snapshot() {
        return new ProgressSnapshot(
                Map.copyOf(progress),
                Map.copyOf(milestones)
        );
    }

    public static Map<String, Integer> asMapOrEmpty(QuestProgress progress) {
        return progress != null
                ? progress.asMap()
                : Collections.emptyMap();
    }
}
