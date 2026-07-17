package de.htwsaar.stl.questplugin.quests.progress;

import de.htwsaar.stl.questplugin.quests.model.Objective;
import lombok.Getter;

//ObjectiveProgress verbindet ein Objective, zum Beispiel Spinnen töten,
// mit seinem passenden Fortschrittszähler.
public class ObjectiveProgress {

    private final QuestProgress questProgress;
    @Getter
    private final Objective objective;


    public ObjectiveProgress(Objective objective) {
        int targetAmount = objective.getAmount();
        questProgress = new QuestProgress(targetAmount);
        this.objective = objective;

    }

    public boolean isCompleted() {
        return questProgress.isCompleted();
    }

    public int getCurrentProgress() {
        return questProgress.getCurrentProgress();
    }

    public void increment() {
        questProgress.increment();
    }
}
