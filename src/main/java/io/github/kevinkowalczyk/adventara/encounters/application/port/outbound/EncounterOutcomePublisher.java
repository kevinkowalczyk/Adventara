package io.github.kevinkowalczyk.adventara.encounters.application.port.outbound;

import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterFinishedEvent;
import java.util.concurrent.CompletionStage;

/** Publishes immutable results and acknowledges their application to player progress. */
public interface EncounterOutcomePublisher {
    /**
     * Publishes a result without blocking the caller or waiting for entity cleanup.
     * May be called from any thread; dispatch retains the event transport semantics.
     * Event dispatch may be deferred when invoked from another event handler.
     * Completion callbacks have no implicit player or region execution context.
     *
     * @param event the terminal result including the originating login generation
     * @return completion after the result handler applies or rejects the result;
     *         exceptional when result processing fails
     */
    CompletionStage<Void> publish(EncounterFinishedEvent event);
}
