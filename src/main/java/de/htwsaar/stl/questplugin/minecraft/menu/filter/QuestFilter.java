package de.htwsaar.stl.questplugin.minecraft.menu.filter;

import de.htwsaar.stl.questplugin.status.enums.QuestStatus;
import lombok.Getter;

import java.util.function.Predicate;

public enum QuestFilter {
    ALL("All Quests"),
    LOCKED("Locked Quests"),
    UNLOCKED("Unlocked Quests"),
    ACTIVE("Active Quests"),
    READY("Ready Quests"),
    COMPLETED("Completed Quests");

    @Getter
    private final String displayName;

    public Predicate<QuestStatus> predicate() {
        return switch (this) {
            case UNLOCKED -> status -> status == QuestStatus.UNLOCKED;
            case LOCKED -> status -> status == QuestStatus.LOCKED;
            case ACTIVE -> status -> status == QuestStatus.ACTIVE;
            case READY -> status -> status == QuestStatus.READY;
            case COMPLETED -> status -> status == QuestStatus.COMPLETED;
            default -> status -> true;
        };
    }

    QuestFilter(String displayName) {
        this.displayName = displayName;
    }

    public QuestFilter next() {
        QuestFilter[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public QuestFilter previous() {
        QuestFilter[] values = values();
        return values[(ordinal() - 1 + values.length) % values.length];
    }
}
