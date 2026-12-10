package io.github.kevinkowalczyk.adventara.encounters.infrastructure.adapter;

import io.github.kevinkowalczyk.adventara.encounters.application.model.EncounterStartAnsweredEvent;
import io.github.kevinkowalczyk.adventara.encounters.application.model.EncounterStartResult;
import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterStartFeedback;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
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
