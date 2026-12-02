package io.github.kevinkowalczyk.adventara.skills.domain.progression.experience;

import io.github.kevinkowalczyk.adventara.skills.domain.experience.Experience;

public record LinearExperienceCurve(int base, int increment) implements ExperienceCurve {
    @Override
    public long xpRequiredForLevel(int level) {
        long wholeXp = Math.addExact(base, Math.multiplyExact((long) increment, level - 1L));
        return Experience.fromWholeXp(wholeXp);
    }
}
