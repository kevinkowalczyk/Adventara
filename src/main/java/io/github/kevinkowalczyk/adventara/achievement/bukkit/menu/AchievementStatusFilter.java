package io.github.kevinkowalczyk.adventara.achievement.bukkit.menu;

import io.github.kevinkowalczyk.adventara.achievement.bukkit.menu.card.AchievementMenuTexts;

public enum AchievementStatusFilter {
    ALL,
    LOCKED,
    BLOCKED,
    UNLOCKED;

    public String displayName() {
        return AchievementMenuTexts.filter(this);
    }

    public AchievementStatusFilter previous() {
        return values()[Math.floorMod(ordinal() - 1, values().length)];
    }

    public AchievementStatusFilter next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
