package de.htwsaar.stl.adventara.encounters.domain.service;

import de.htwsaar.stl.adventara.encounters.domain.events.EncounterFinishedEvent;
import java.util.concurrent.CompletionStage;

/** Publishes immutable results and acknowledges their application to player progress. */
public interface EncounterOutcomePublisher {
    /**
     * Publishes a result without blocking the caller or waiting for entity cleanup.
     * Event dispatch may be deferred when invoked from another event handler.
     *
     * @param event the terminal result including the originating login generation
     * @return completion after the result handler applies or rejects the result;
     *         exceptional when result processing fails
     */
    CompletionStage<Void> publish(EncounterFinishedEvent event);
}
