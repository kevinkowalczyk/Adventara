package de.htwsaar.stl.adventara.quest.domain.model;

import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
import de.htwsaar.stl.adventara.quest.domain.model.objective.Objective;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.Requirement;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * Immutable quest definition loaded from configuration. Instances are shared across features and
 * threads; use {@link #toBuilder()} to derive a modified copy.
 */
@Getter
public final class Quest {

    private final String id;
    private final String name;
    private final String description;
    private final Availability method;
    private final QuestType questType;
    private final boolean deprecated;

    private final List<Objective> objectives;
    private final List<Reward> rewards;
    private final List<Requirement> requirements;

    @Builder(toBuilder = true)
    private Quest(
            String id,
            String name,
            String description,
            Availability method,
            QuestType questType,
            boolean deprecated,
            List<? extends Objective> objectives,
            List<Reward> rewards,
            List<? extends Requirement> requirements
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
