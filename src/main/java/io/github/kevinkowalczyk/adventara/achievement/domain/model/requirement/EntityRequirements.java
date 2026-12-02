package io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement;

import java.util.Objects;

/** Groups immutable achievement conditions measured from entity progress. */
public final class EntityRequirements {

    private EntityRequirements() {
    }

    /** Requires a cumulative count of eligible entity kills across all entity targets. */
    public record Killed(int requiredProgress) implements AchievementRequirement {

        public Killed {
            if (requiredProgress <= 0) {
                throw new IllegalArgumentException("Required progress must be positive");
            }
        }

        @Override
        public AchievementProgressKey progressKey() {
            return new AchievementProgressKey(AchievementRequirementType.ENTITY_KILLED,
                    AchievementTarget.All.INSTANCE);
        }
    }

    /** Requires a cumulative count of eligible kills of one exact enemy key. */
    public record OfType(AchievementTarget.Entity entity, int requiredProgress)
            implements AchievementRequirement {

        public OfType {
            Objects.requireNonNull(entity);
            if (requiredProgress <= 0) {
                throw new IllegalArgumentException("Required progress must be positive");
            }
        }

        @Override
        public AchievementProgressKey progressKey() {
            return new AchievementProgressKey(AchievementRequirementType.ENTITY_KILLED,
                    entity);
        }
    }
}
