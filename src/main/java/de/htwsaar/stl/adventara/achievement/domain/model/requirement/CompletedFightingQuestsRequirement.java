package de.htwsaar.stl.adventara.achievement.domain.model.requirement;

/** Requires a count of distinct completed fighting quests. */
public record CompletedFightingQuestsRequirement(int requiredProgress)
        implements AchievementRequirement {

    public CompletedFightingQuestsRequirement {
        if (requiredProgress <= 0) {
            throw new IllegalArgumentException("Required progress must be positive");
        }
    }

    @Override
    public AchievementProgressKey progressKey() {
        return new AchievementProgressKey(AchievementRequirementType.FIGHTING_QUEST_COMPLETED,
                AchievementTarget.All.INSTANCE);
    }
}
