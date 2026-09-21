package de.htwsaar.stl.questplugin.minecraft.questmenu.filter;

import lombok.Getter;

/** Defines which campaign scope contributes quests to the quest menu. */
public enum QuestScopeFilter {
    CURRENT("Current Campaign + Standalone"),
    CURRENT_CAMPAIGN("Current Campaign Only"),
    ALL_ACTIVE("All Active Campaigns + Standalone"),
    STANDALONE("Standalone Only");

    @Getter
    private final String displayName;

    QuestScopeFilter(String displayName) {
        this.displayName = displayName;
    }

    public QuestScopeFilter next() {
        QuestScopeFilter[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public QuestScopeFilter previous() {
        QuestScopeFilter[] values = values();
        return values[(ordinal() - 1 + values.length) % values.length];
    }
}
