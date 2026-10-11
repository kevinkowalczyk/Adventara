package de.htwsaar.stl.adventara.encounters.infrastructure.listener;

import de.htwsaar.stl.adventara.encounters.application.port.EncounterStartFeedback;
import de.htwsaar.stl.adventara.encounters.application.port.inbound.EncounterService;
import de.htwsaar.stl.adventara.encounters.domain.events.EncounterStartRequestedEvent;
import de.htwsaar.stl.adventara.encounters.application.model.EncounterStartResult;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.greenrobot.eventbus.Subscribe;
import org.springframework.stereotype.Component;

/** Bridges explicit dialogue confirmations to the encounter lifecycle without blocking. */
@Slf4j
@Component
@RequiredArgsConstructor
public class EncounterStartListener {

    private final DomainEventSubscriptions eventSubscriptions;
    private final EncounterService encounters;
    private final EncounterStartFeedback feedback;

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public void onStartRequested(EncounterStartRequestedEvent event) {
        try {
            encounters.start(event.player(), event.npcId(), event.encounterId())
                    .whenComplete((result, failure) -> {
                        if (failure != null) {
                            reportFailure(event, failure);
                        } else {
                            feedback.send(event.player(), result);
                        }
                    });
        } catch (RuntimeException failure) {
            reportFailure(event, failure);
        }
    }

    private void reportFailure(EncounterStartRequestedEvent event, Throwable failure) {
        log.error("Cannot start encounter {} for player {} via NPC {}",
                event.encounterId(), event.player(), event.npcId(), failure);
        feedback.send(event.player(), EncounterStartResult.FAILED);
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
