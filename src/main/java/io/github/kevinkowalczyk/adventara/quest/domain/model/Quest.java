package io.github.kevinkowalczyk.adventara.quest.domain.model;

import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.Requirement;
import lombok.Builder;

import java.util.List;

/**
 * Immutable quest definition loaded from configuration. Instances are shared across features and
 * threads; use {@link #toBuilder()} to derive a modified copy.
 */
public record Quest(
        QuestId id,
        String name,
        String description,
        Availability method,
        QuestType questType,
        boolean deprecated,
        List<Objective> objectives,
        List<Reward> rewards,
        List<Requirement> requirements
) {

    @Builder(toBuilder = true)
    public Quest(
            QuestId id,
            String name,
            String description,
            Availability method,
            QuestType questType,
            boolean deprecated,
            List<Objective> objectives,
            List<Reward> rewards,
            List<Requirement> requirements
    ) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.method = method;
        this.questType = questType;
        this.deprecated = deprecated;
        this.objectives = objectives == null ? List.of() : List.copyOf(objectives);
        this.rewards = rewards == null ? List.of() : List.copyOf(rewards);
        this.requirements = requirements == null ? List.of() : List.copyOf(requirements);
    }
}
