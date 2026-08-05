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

    // Objective Title -> Set<Milestone>
    private final Map<String, Set<QuestProgressMileStone>> milestones = new HashMap<>();

    // Gets current Progress for objective title.
    public int getProgress(String objectiveTitle) {
        return progress.getOrDefault(objectiveTitle, 0);
    }

    public void registerProgress(QuestTargetType target, List<Objective> objectives) {
        for (Objective objective : objectives) {
            if (objective.getTarget() == target && objective.getAmount() > getProgress(objective.getTitle())) {
                progress.merge(objective.getTitle(), 1, Integer::sum);
            }
        }
    }

    public boolean isCompleted(List<Objective> objectives) {
        return objectives.stream()
                .allMatch(o -> getProgress(o.getTitle()) >= o.getAmount());
    }
    public boolean isDone(Objective objective) {
        return getProgress(objective.getTitle()) >= objective.getAmount();
    }

    public Map<String, Integer> asMap() {
        return Map.copyOf(progress);
    }
    public void addMilestone(String objectiveTitle,  QuestProgressMileStone milestone) {
        milestones.computeIfAbsent(objectiveTitle, k ->
                        new HashSet<>())
                .add(milestone);
    }

    // Example: Kill 10 Zombies -> Set<QuestProgressMileStone> -> [QUARTER, HALF]
    public boolean hasReachedMilestone(String objectiveTitle, QuestProgressMileStone milestone) {
        return milestones.getOrDefault(objectiveTitle, Set.of())
                .contains(milestone);
    }
}