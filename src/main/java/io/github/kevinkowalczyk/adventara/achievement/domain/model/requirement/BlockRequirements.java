package io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement;

import java.util.Objects;

/** Groups immutable achievement conditions measured from block progress. */
public final class BlockRequirements {

    private BlockRequirements() {
    }

    /** Requires a cumulative count of eligible block breaks across all block targets. */
    public record Broken(int requiredProgress) implements AchievementRequirement {

        public Broken {
            if (requiredProgress <= 0) {
                throw new IllegalArgumentException("Required progress must be positive");
            }
        }

        @Override
        public AchievementProgressKey progressKey() {
            return new AchievementProgressKey(AchievementRequirementType.BLOCK_BROKEN,
                    AchievementTarget.All.INSTANCE);
        }
    }

    /** Requires a cumulative count of eligible breaks of one exact block key. */
    public record OfType(AchievementTarget.Block block, int requiredProgress)
            implements AchievementRequirement {

        public OfType {
            Objects.requireNonNull(block);
            if (requiredProgress <= 0) {
                throw new IllegalArgumentException("Required progress must be positive");
            }
        }

        @Override
        public AchievementProgressKey progressKey() {
            return new AchievementProgressKey(AchievementRequirementType.BLOCK_BROKEN,
                    block);
        }
    }

    /** Requires a cumulative count of eligible blocks belonging to one platform tag. */
    public record OfTag(AchievementTarget.BlockTag tag, int requiredProgress)
            implements AchievementRequirement {

        public OfTag {
            Objects.requireNonNull(tag);
            if (requiredProgress <= 0) {
                throw new IllegalArgumentException("Required progress must be positive");
            }
        }

        @Override
        public AchievementProgressKey progressKey() {
            return new AchievementProgressKey(AchievementRequirementType.BLOCK_BROKEN, tag);
        }
    }
}
