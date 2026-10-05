package de.htwsaar.stl.adventara.achievement.domain.model.requirement;

import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
import java.util.Objects;

/** Requires a count of distinct completed quests in one category. */
public record CompletedQuestsInCategoryRequirement(QuestType category, int requiredProgress)
        implements AchievementRequirement {

    public CompletedQuestsInCategoryRequirement {
        Objects.requireNonNull(category);
        if (requiredProgress <= 0) {
            throw new IllegalArgumentException("Required progress must be positive");
        }
    }

    @Override
    public AchievementProgressKey progressKey() {
        return new AchievementProgressKey(AchievementRequirementType.QUEST_CATEGORY_COMPLETED,
                new AchievementTarget.QuestCategory(category));
    }
}
