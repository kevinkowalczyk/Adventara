package de.htwsaar.stl.adventara.shared.infrastructure.adapter;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import de.htwsaar.stl.adventara.shared.domain.DomainEvent;
import java.util.Objects;
import org.springframework.stereotype.Component;

/** Keeps existing synchronous Guava dispatch and subscriber isolation behind the event port. */
@Component
public final class GuavaDomainEventPublisher implements DomainEventPublisher {

    private final EventBus eventBus;

    public GuavaDomainEventPublisher(EventBus eventBus) {
        this.eventBus = Objects.requireNonNull(eventBus, "eventBus");
    }

    @Override
    public void publish(DomainEvent event) {
        eventBus.post(Objects.requireNonNull(event, "event"));
    }
}
