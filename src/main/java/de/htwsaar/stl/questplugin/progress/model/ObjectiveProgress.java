package de.htwsaar.stl.questplugin.progress.model;

import de.htwsaar.stl.questplugin.quest.model.Objective;
import lombok.Getter;

//ObjectiveProgress verbindet ein Objective, zum Beispiel Spinnen töten,
// mit seinem passenden Fortschrittszähler.
public class ObjectiveProgress {

    private final QuestProgressImpl questProgressImpl;
    @Getter
    private final Objective objective;


    public ObjectiveProgress(Objective objective) {
        this(objective, 0);
    }

    public ObjectiveProgress(Objective objective, int currentProgress) {
        this.objective = objective;
        questProgressImpl = new QuestProgressImpl(objective.getAmount(), currentProgress);
    }

    public boolean isCompleted() {
        return questProgressImpl.isCompleted();
    }

    public int getCurrentProgress() {
        return questProgressImpl.getCurrentProgress();
    }

    public void increment() {
        questProgressImpl.increment();
    }
}
