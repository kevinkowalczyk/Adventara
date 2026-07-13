package de.htwsaar.stl.questplugin.quests.progress;

public class QuestProgress {

    private final int targetAmount;
    private int currentProgress = 0;

    public QuestProgress(int targetAmount) {
        this.targetAmount = targetAmount;
    }

    public int getCurrentProgress() {
        return currentProgress;
    }

    public boolean isCompleted() {
        return currentProgress >= targetAmount;
    }

    public int getTargetAmount() {
        return targetAmount;
    }

}
