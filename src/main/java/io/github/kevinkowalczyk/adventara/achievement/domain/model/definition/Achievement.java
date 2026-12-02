package io.github.kevinkowalczyk.adventara.achievement.domain.model.definition;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementRequirement;
import java.util.Set;

/**
 * Immutable definition; identity is its stable registry key, independent of presentation.
 */
public record Achievement(
        String title,
        String description,
        String category,
        AchievementRank rank,
        int sortOrder,
        AchievementRequirement requirement,
        Set<String> prerequisites
) {
    public Achievement(
            String title,
            String description,
            AchievementRank rank,
            AchievementRequirement requirement
    ) {
        this(title, description, "Quests", rank, 0, requirement, Set.of());
    }

    public Achievement(
            String title,
            String description,
            String category,
            AchievementRank rank,
            int sortOrder,
            AchievementRequirement requirement,
            Set<String> prerequisites
    ) {
        this.title = title;
        this.description = description;
        this.category = category;
        this.rank = rank;
        this.sortOrder = sortOrder;
        this.requirement = requirement;
        this.prerequisites = Set.copyOf(prerequisites);
    }
}
