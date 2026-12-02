package io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement;

import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import java.util.Objects;

/** Groups immutable achievement conditions measured from structure progress. */
public final class StructureRequirements {

    private StructureRequirements() {
    }

    /** Requires a count of distinct structure discoveries across all structure types. */
    public record Discovered(int requiredProgress) implements AchievementRequirement {

        public Discovered {
            if (requiredProgress <= 0) {
                throw new IllegalArgumentException("Required progress must be positive");
            }
        }

        @Override
        public AchievementProgressKey progressKey() {
            return new AchievementProgressKey(AchievementRequirementType.STRUCTURE_DISCOVERED,
                    AchievementTarget.All.INSTANCE);
        }
    }

    /** Requires a count of distinct discoveries of one structure type. */
    public record OfType(StructureType structure, int requiredProgress)
            implements AchievementRequirement {

        public OfType {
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
}
