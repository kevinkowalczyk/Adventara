package de.htwsaar.stl.adventara.achievement.bukkit.menu;

public enum AchievementStatusFilter {
    ALL,
    LOCKED,
    UNLOCKED;
    public AchievementStatusFilter next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
