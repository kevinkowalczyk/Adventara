package de.htwsaar.stl.questplugin.progress.model;

import de.htwsaar.stl.questplugin.quests.model.Objective;
import de.htwsaar.stl.questplugin.quests.model.enums.QuestTargetType;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Map;

@RequiredArgsConstructor
public class QuestProgress {

    // Objective Title mapped to its current Progress.
    private final Map<String, Integer> progress;

    // Gets current Progress for objective title.
    public int getProgress(String objectiveTitle) {
        return progress.getOrDefault(objectiveTitle, 0);
    }

    // increments objective amount for given target.
    public void registerProgress(QuestTargetType target, List<Objective> objectives) {
        for (Objective objective : objectives) {
            if (objective.getTarget() == target && objective.getAmount() > getProgress(objective.getTitle())) {
                progress.merge(objective.getTitle(), 1, Integer::sum);
            }
        }
    }

    // returns true if every objective in the Quest is completed.
    public boolean isCompleted(List<Objective> objectives) {
        return objectives.stream()
                .allMatch(o -> getProgress(o.getTitle()) >= o.getAmount());
    }

    // Returns the Progress.
    public Map<String, Integer> asMap() {
        return Map.copyOf(progress);
    }
}