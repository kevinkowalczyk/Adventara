package io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;

/** Semantic sources understood by achievement progress providers. */
public enum AchievementRequirementType {
    FIGHTING_QUEST_COMPLETED,
    WOOD_QUEST_COMPLETED,
    QUEST_COMPLETED,
    QUEST_CATEGORY_COMPLETED,
    CAMPAIGN_COMPLETED,
    SKILL_LEVEL,
    STRUCTURE_DISCOVERED,
    BLOCK_BROKEN,
    ENTITY_KILLED;

    public boolean accepts(AchievementTarget target) {
        return switch (this) {
            case FIGHTING_QUEST_COMPLETED, WOOD_QUEST_COMPLETED ->
                    target == AchievementTarget.All.INSTANCE;
            case QUEST_COMPLETED -> target == AchievementTarget.All.INSTANCE
                    || target instanceof AchievementTarget.QuestId;
            case CAMPAIGN_COMPLETED -> target == AchievementTarget.All.INSTANCE
                    || target instanceof AchievementTarget.CampaignId;
            case QUEST_CATEGORY_COMPLETED -> target instanceof AchievementTarget.QuestCategory;
            case SKILL_LEVEL -> target instanceof AchievementTarget.Skill;
            case STRUCTURE_DISCOVERED -> target == AchievementTarget.All.INSTANCE
                    || target instanceof AchievementTarget.Structure;
            case BLOCK_BROKEN -> target == AchievementTarget.All.INSTANCE
                    || target instanceof AchievementTarget.Block
                            || target instanceof AchievementTarget.BlockTag;
            case ENTITY_KILLED -> target == AchievementTarget.All.INSTANCE
                    || target instanceof AchievementTarget.Entity;
        };
    }
}
