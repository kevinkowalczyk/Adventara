package io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound;

import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.ConditionContext;
import java.util.UUID;

/** Captures the player state that dialogue conditions are evaluated against. */
public interface DialogueConditionSource {
    /**
     * Reads quest statuses, skills and encounter statuses once into an immutable context.
     *
     * @param player player whose state is captured
     * @return immutable snapshot; later changes do not affect it
     */
    ConditionContext snapshot(UUID player);
}
