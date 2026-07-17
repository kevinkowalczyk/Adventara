package de.htwsaar.stl.questplugin.quests.progress;

import lombok.Getter;

//QuestProgress ist ein allgemeiner Zähler, der den Fortschritt eines einzelnen Quest-Ziels zählt.
@Getter
public class QuestProgress {

    private final int targetAmount;

    private int currentProgress = 0;

    public QuestProgress(int targetAmount) {
        this.targetAmount = targetAmount;
    }

    public boolean isCompleted() {
        return currentProgress >= targetAmount;
    }

    public void increment() {
        if (!isCompleted()) {
            currentProgress++;
        }
    }
}