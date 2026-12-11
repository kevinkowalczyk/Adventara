package io.github.kevinkowalczyk.adventara.encounters.infrastructure.listener;

import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterStartUseCase;
import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterStartRequestedEvent;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.greenrobot.eventbus.Subscribe;
import org.springframework.stereotype.Component;

/** Starts the encounter an NPC dialogue asked for. */
@Component
@RequiredArgsConstructor
public class EncounterStartListener {
    private final DomainEventSubscriptions eventSubscriptions;
    private final EncounterStartUseCase starts;

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public void onStartRequested(EncounterStartRequestedEvent event) {
        starts.requestStart(event.player(), event.npcId(), event.encounterId());
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
