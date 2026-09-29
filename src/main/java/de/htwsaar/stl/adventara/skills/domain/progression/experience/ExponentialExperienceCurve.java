package de.htwsaar.stl.adventara.skills.domain.progression.experience;

import de.htwsaar.stl.adventara.skills.domain.experience.Experience;

public record ExponentialExperienceCurve(int base, double increment) implements ExperienceCurve {

    @Override
    public long xpRequiredForLevel(int level) {
        return Experience.fromWholeXp(Math.round(base * Math.pow(increment, level - 1)));
    }
}
