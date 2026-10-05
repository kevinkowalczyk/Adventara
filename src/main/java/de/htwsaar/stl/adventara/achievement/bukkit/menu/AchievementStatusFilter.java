package de.htwsaar.stl.adventara.achievement.bukkit.menu;

public enum AchievementStatusFilter {
    ALL,
    LOCKED,
    UNLOCKED;
    public String displayName() {
        return switch (this) {
            case ALL -> "ALL";
            case LOCKED -> "Locked";
            case UNLOCKED -> "Unlocked";
        };
    }

    public AchievementStatusFilter previous() {
        return values()[Math.floorMod(ordinal() - 1, values().length)];
    }

    public AchievementStatusFilter next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
