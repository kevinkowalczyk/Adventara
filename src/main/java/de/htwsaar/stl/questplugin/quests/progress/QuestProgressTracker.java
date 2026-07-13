package de.htwsaar.stl.questplugin.quests.progress;


import de.htwsaar.stl.questplugin.quests.model.Objective;
import lombok.Getter;

import java.util.List;

public class QuestProgressTracker {

    @Getter
    private List<ObjectiveProgress> objectiveProgressList;

    public QuestProgressTracker(List<Objective> objectives) {
        //nimm alle Objectives, mach aus jedem ein ObjectiveProgress, und sammle sie in einer Liste
        objectiveProgressList = objectives.stream().map(ObjectiveProgress::new).toList();

    }


}
