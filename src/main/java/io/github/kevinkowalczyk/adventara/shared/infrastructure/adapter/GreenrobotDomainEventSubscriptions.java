package io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter;

import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import java.util.Objects;
import org.greenrobot.eventbus.EventBus;
import org.springframework.stereotype.Component;

/** Registers native Greenrobot subscribers on the shared event bus. */
@Component
public final class GreenrobotDomainEventSubscriptions implements DomainEventSubscriptions {

    private final EventBus eventBus;

    public GreenrobotDomainEventSubscriptions(EventBus eventBus) {
        this.eventBus = Objects.requireNonNull(eventBus, "eventBus");
    }

    @Override
    public synchronized void register(Object listener) {
        Objects.requireNonNull(listener, "listener");
        if (!eventBus.isRegistered(listener)) {
            eventBus.register(listener);
        }
    }

    @Override
    public synchronized void unregister(Object listener) {
        Objects.requireNonNull(listener, "listener");
        if (eventBus.isRegistered(listener)) {
            eventBus.unregister(listener);
        }
    }
}
