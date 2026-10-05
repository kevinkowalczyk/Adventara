package de.htwsaar.stl.adventara.achievement.domain.model.requirement;

import java.util.Objects;

/** Requires a cumulative count of eligible breaks of one block classification. */
public record BrokenBlockTypeRequirement(AchievementTarget.Block block, int requiredProgress)
        implements AchievementRequirement {

    public BrokenBlockTypeRequirement {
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
