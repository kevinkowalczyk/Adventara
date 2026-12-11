package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound.DialogueConditionSource;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.ConditionContext;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Returns a fixed context, or queued contexts in order, without reading any feature. */
public final class FixedDialogueConditionSource implements DialogueConditionSource {
    private final Deque<ConditionContext> queued = new ArrayDeque<>();
    private ConditionContext current = new ConditionContext(Map.of(), List.of(), Map.of());
    private int snapshots;

    /** Sets the context returned once the queued contexts are used up. */
    public void set(ConditionContext context) {
        current = context;
    }

    /** Queues contexts that are returned before the fixed one. */
    public void queue(ConditionContext... contexts) {
        queued.addAll(List.of(contexts));
    }

    public int snapshots() {
        return snapshots;
    }

    @Override
    public ConditionContext snapshot(UUID player) {
        snapshots++;
        return queued.isEmpty() ? current : queued.removeFirst();
    }
}
