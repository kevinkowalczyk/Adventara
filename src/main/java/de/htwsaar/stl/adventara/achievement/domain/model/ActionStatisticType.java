package de.htwsaar.stl.adventara.achievement.domain.model;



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
                    case BLOCK_BROKEN -> target instanceof AchievementTarget.Block;
                    case ENTITY_KILLED -> target instanceof AchievementTarget.Entity;
                };
    }
}
