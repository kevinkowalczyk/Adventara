package io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import java.util.Objects;

/** Groups immutable achievement conditions measured from quest progress. */
public final class QuestRequirements {

    private QuestRequirements() {
    }

    /** Requires a count of distinct completed quests across the catalogue. */
    public record Completed(int requiredProgress) implements AchievementRequirement {

        public Completed {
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

    /** Requires completion of one configured quest. */
    public record SpecificQuest(AchievementTarget.QuestId quest) implements AchievementRequirement {

        public SpecificQuest {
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

    /** Requires a count of distinct completed quests in one category. */
    public record InCategory(QuestType category, int requiredProgress)
            implements AchievementRequirement {

        public InCategory {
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

    /** Requires a count of distinct completed fighting quests. */
    public record Fighting(int requiredProgress) implements AchievementRequirement {

        public Fighting {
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

    /** Requires a count of distinct completed quests containing a wood objective. */
    public record Wood(int requiredProgress) implements AchievementRequirement {

        public Wood {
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
}
