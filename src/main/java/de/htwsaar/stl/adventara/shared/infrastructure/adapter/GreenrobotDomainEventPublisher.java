package de.htwsaar.stl.adventara.shared.infrastructure.adapter;

import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import de.htwsaar.stl.adventara.shared.domain.DomainEvent;
import java.util.Objects;
import org.greenrobot.eventbus.EventBus;
import org.springframework.stereotype.Component;

/** Publishes domain events through Greenrobot EventBus using its synchronous POSTING mode. */
@Component
public final class GreenrobotDomainEventPublisher implements DomainEventPublisher {

    private final EventBus eventBus;

    public GreenrobotDomainEventPublisher(EventBus eventBus) {
        this.eventBus = Objects.requireNonNull(eventBus, "eventBus");
    }

    @Override
    public void publish(DomainEvent event) {
        eventBus.post(Objects.requireNonNull(event, "event"));
    }
}
