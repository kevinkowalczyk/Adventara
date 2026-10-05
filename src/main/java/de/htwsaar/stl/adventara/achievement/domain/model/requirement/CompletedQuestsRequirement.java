package de.htwsaar.stl.adventara.achievement.domain.model.requirement;

/** Requires a count of distinct completed quests across the catalogue. */
public record CompletedQuestsRequirement(int requiredProgress)
        implements AchievementRequirement {

    public CompletedQuestsRequirement {
        if (requiredProgress <= 0) {
            throw new IllegalArgumentException("Required progress must be positive");
        }
    }

    @Override
    public AchievementProgressKey progressKey() {
        return new AchievementProgressKey(AchievementRequirementType.QUEST_COMPLETED,
                AchievementTarget.All.INSTANCE);
    }
}
