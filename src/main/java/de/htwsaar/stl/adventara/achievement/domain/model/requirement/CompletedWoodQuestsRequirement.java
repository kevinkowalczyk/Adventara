package de.htwsaar.stl.adventara.achievement.domain.model.requirement;

/** Requires a count of distinct completed quests containing a wood objective. */
public record CompletedWoodQuestsRequirement(int requiredProgress)
        implements AchievementRequirement {

    public CompletedWoodQuestsRequirement {
        if (requiredProgress <= 0) {
            throw new IllegalArgumentException("Required progress must be positive");
        }
    }

    @Override
    public AchievementProgressKey progressKey() {
        return new AchievementProgressKey(AchievementRequirementType.WOOD_QUEST_COMPLETED,
                AchievementTarget.All.INSTANCE);
    }
}
