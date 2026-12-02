package io.github.kevinkowalczyk.adventara.quest.domain.service;

import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.Requirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.RequirementContext;
import java.util.Collection;
import java.util.Objects;

/**
 * Applies quest-requirement rules to one immutable player-state context.
 * Evaluation may run on any thread; it performs no I/O, scheduling or state changes.
 */
public final class QuestRequirementEvaluator {

    /**
     * Checks whether every supplied requirement is met by the same player-state context.
     *
     * @param requirements the quest requirements to evaluate
     * @param context the immutable completed-quest, skill and NPC context
     * @return {@code true} when every requirement is met, including when the collection is empty
     * @throws NullPointerException if the requirements or context is {@code null}
     */
    public boolean areMet(
            Collection<Requirement> requirements,
            RequirementContext context
    ) {
        Objects.requireNonNull(requirements, "requirements");
        Objects.requireNonNull(context, "context");
        return requirements.stream().allMatch(requirement -> requirement.isMet(context));
    }
}
