package de.htwsaar.stl.questplugin.quests.progress;

import lombok.Getter;

//QuestProgress ist ein allgemeiner Zähler, der den Fortschritt eines einzelnen Quest-Ziels zählt.
@Getter
public class QuestProgressImpl {

    private final int targetAmount;
    private int currentProgress;

    public QuestProgressImpl(int targetAmount) {
        this(targetAmount, 0);
    }

    public QuestProgressImpl(int targetAmount, int currentProgress) {
        this.targetAmount = targetAmount;
        this.currentProgress = currentProgress;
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