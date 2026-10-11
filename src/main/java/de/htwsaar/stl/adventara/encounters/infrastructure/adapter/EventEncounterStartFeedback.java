package de.htwsaar.stl.adventara.encounters.infrastructure.adapter;

import de.htwsaar.stl.adventara.encounters.application.model.EncounterStartAnsweredEvent;
import de.htwsaar.stl.adventara.encounters.application.model.EncounterStartResult;
import de.htwsaar.stl.adventara.encounters.application.port.EncounterStartFeedback;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Answers start requests by publishing an event that other features may render. */
@Component
@RequiredArgsConstructor
public class EventEncounterStartFeedback implements EncounterStartFeedback {
    private final DomainEventPublisher events;

    @Override
    public void send(UUID playerId, EncounterStartResult result) {
        events.publish(new EncounterStartAnsweredEvent(playerId, result));
    }
}
