package de.htwsaar.stl.questplugin.progress.milestone;

import lombok.Getter;

public enum QuestProgressMileStone {
    NONE(0),
    QUARTER(25),
    HALF(50),
    THREE_QUARTERS(75),
    DONE(100);

    @Getter
    private final int percentage;

    QuestProgressMileStone(int percentage) {
        this.percentage = percentage;
    }
}