package de.htwsaar.stl.questplugin.ability.model;

public record LevelUpResult(int levelsGained, int newLevel) {

    public static LevelUpResult none(int currentLevel) {
        return new LevelUpResult(0, currentLevel);
    }

    public boolean leveledUp() {
        return levelsGained > 0;
    }
}
