package io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter;

import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import io.github.kevinkowalczyk.adventara.shared.domain.DomainEvent;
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
