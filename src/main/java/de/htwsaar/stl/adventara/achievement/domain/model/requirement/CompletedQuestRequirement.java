package de.htwsaar.stl.adventara.achievement.domain.model.requirement;

import java.util.Objects;

/** Requires completion of one configured quest. */
public record CompletedQuestRequirement(AchievementTarget.QuestId quest)
        implements AchievementRequirement {

    public CompletedQuestRequirement {
        Objects.requireNonNull(quest);
    }

    @Override
    public int requiredProgress() {
        return 1;
    }

    @Override
    public AchievementProgressKey progressKey() {
        return new AchievementProgressKey(AchievementRequirementType.QUEST_COMPLETED,
                quest);
    }
}
