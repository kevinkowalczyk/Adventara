package de.htwsaar.stl.questplugin.quests.progress;


import de.htwsaar.stl.questplugin.quests.model.Objective;
import de.htwsaar.stl.questplugin.quests.model.enums.QuestTargetType;
import lombok.Getter;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

//QuestProgressTracker verwaltet alle Fortschrittszähler einer Quest,
// erhöht den passenden Zähler und erkennt,
// wann die gesamte Quest abgeschlossen ist.
public class QuestProgressTracker {

    @Getter
    private final List<ObjectiveProgress> objectiveProgressList;

    public QuestProgressTracker(List<Objective> objectives) {
        //nimm alle Objectives, mach aus jedem ein ObjectiveProgress, und sammle sie in einer Liste
        objectiveProgressList = objectives.stream()
                .map(ObjectiveProgress::new)
                .toList();

    }

    public Map<String, Integer> currentProgress() {
        return objectiveProgressList.stream().
                collect(Collectors.toMap(objective -> objective.getObjective().getTitle(),
                        ObjectiveProgress::getCurrentProgress));
    }

    public void registerProgress(QuestTargetType target) {
        for (ObjectiveProgress objectiveProgress : objectiveProgressList) {
            if (objectiveProgress.getObjective().getTarget() == target) {
                objectiveProgress.increment();
            }
        }
    }

    public boolean isQuestCompleted() {
        return objectiveProgressList.stream()
                .allMatch(ObjectiveProgress::isCompleted);
    }

}
