package de.htwsaar.stl.adventara.achievement.domain.model.requirement;

import de.htwsaar.stl.adventara.exploration.domain.model.StructureType;
import java.util.Objects;

/** Requires a count of distinct discoveries of one structure type. */
public record DiscoveredStructureTypeRequirement(StructureType structure, int requiredProgress)
        implements AchievementRequirement {

    public DiscoveredStructureTypeRequirement {
        Objects.requireNonNull(structure);
        if (requiredProgress <= 0) {
            throw new IllegalArgumentException("Required progress must be positive");
        }
    }

    @Override
    public AchievementProgressKey progressKey() {
        return new AchievementProgressKey(AchievementRequirementType.STRUCTURE_DISCOVERED,
                new AchievementTarget.Structure(structure));
    }
}
