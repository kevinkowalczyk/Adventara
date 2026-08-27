package de.htwsaar.stl.questplugin.skills.domain.progression.experience;

public record ExponentialExperienceCurve(int base, double increment) implements ExperienceCurve {

    @Override
    public int xpRequiredForLevel(int level) {
        return (int) Math.round(base * Math.pow(increment, level - 1));
    }
}