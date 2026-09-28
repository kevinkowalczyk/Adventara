package de.htwsaar.stl.adventara.quest.bukkit.menu.filter;

import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import lombok.Getter;

import java.util.function.Predicate;

public enum QuestStatusFilter {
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

    QuestStatusFilter(String displayName) {
        this.displayName = displayName;
    }

    public QuestStatusFilter next() {
        QuestStatusFilter[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public QuestStatusFilter previous() {
        QuestStatusFilter[] values = values();
        return values[(ordinal() - 1 + values.length) % values.length];
    }
}
