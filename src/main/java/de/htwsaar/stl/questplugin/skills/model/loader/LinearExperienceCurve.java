package de.htwsaar.stl.questplugin.skills.model.loader;

public record LinearExperienceCurve(int base, int increment) implements ExperienceCurve {
    @Override
    public int xpRequiredForLevel(int level) {
        return base + increment * (level  - 1);
    }
}