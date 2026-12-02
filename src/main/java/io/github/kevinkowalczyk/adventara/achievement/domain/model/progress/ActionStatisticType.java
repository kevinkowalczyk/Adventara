package io.github.kevinkowalczyk.adventara.achievement.domain.model.progress;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementTarget;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.ActionStatisticTarget;

/** Only player actions produce persisted cumulative statistics. */
public enum ActionStatisticType {
    BLOCK_BROKEN,
    ENTITY_KILLED;

    public AchievementRequirementType requirementType() {
        return switch (this) {
            case BLOCK_BROKEN -> AchievementRequirementType.BLOCK_BROKEN;
            case ENTITY_KILLED -> AchievementRequirementType.ENTITY_KILLED;
        };
    }

    public boolean accepts(ActionStatisticTarget target) {
        return target == AchievementTarget.All.INSTANCE
                || switch (this) {
                    case BLOCK_BROKEN -> target instanceof AchievementTarget.Block
                            || target instanceof AchievementTarget.BlockTag;
                    case ENTITY_KILLED -> target instanceof AchievementTarget.Entity;
                };
    }
}
