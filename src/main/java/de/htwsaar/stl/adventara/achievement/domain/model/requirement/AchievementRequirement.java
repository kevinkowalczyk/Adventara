package de.htwsaar.stl.adventara.achievement.domain.model.requirement;

import java.util.Objects;

/** A validated, immutable condition evaluated only against already measured domain progress. */
public sealed interface AchievementRequirement
        permits CompletedFightingQuestsRequirement,
                CompletedWoodQuestsRequirement,
                CompletedQuestsRequirement,
                CompletedQuestRequirement,
                CompletedQuestsInCategoryRequirement,
                CompletedCampaignsRequirement,
                CompletedCampaignRequirement,
                SkillLevelRequirement,
                DiscoveredStructuresRequirement,
                DiscoveredStructureTypeRequirement,
                BrokenBlocksRequirement,
                BrokenBlockTypeRequirement,
                KilledEntitiesRequirement,
                KilledEntityTypeRequirement {
    /**
     * Identifies the source measurement shared by requirements with different thresholds.
     *
     * @return source and typed target whose current progress is needed
     */
    AchievementProgressKey progressKey();

    /**
     * Defines the positive progress threshold needed to satisfy this condition.
     *
     * @return required count or level; one for a specific quest or campaign
     */
    int requiredProgress();

    /**
     * Compares an already measured value with this requirement's threshold without side effects.
     *
     * @param context immutable measurements prepared for the current player evaluation
     * @return whether the measured progress reaches the required threshold
     * @throws IllegalArgumentException if the context does not contain this measurement
     */
    default boolean isMet(AchievementContext context) {
        return Objects.requireNonNull(context).progress(progressKey()) >= requiredProgress();
    }
}
