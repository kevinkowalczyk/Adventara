package de.htwsaar.stl.questplugin.skills.domain.progression.experience;

public record LinearExperienceCurve(int base, int increment) implements ExperienceCurve {
    @Override
    public int xpRequiredForLevel(int level) {
        return base + increment * (level  - 1);
    }
}