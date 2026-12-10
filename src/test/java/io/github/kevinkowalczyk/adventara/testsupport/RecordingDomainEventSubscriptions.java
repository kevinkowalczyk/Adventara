package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import java.util.ArrayList;
import java.util.List;

/** Records subscriber lifecycle calls without introducing an event bus in adapter tests. */
public final class RecordingDomainEventSubscriptions implements DomainEventSubscriptions {
    private final List<Object> registered = new ArrayList<>();
    private final List<Object> unregistered = new ArrayList<>();

    @Override
    public void register(Object listener) {
        registered.add(listener);
    }

    @Override
    public void unregister(Object listener) {
        unregistered.add(listener);
    }

    public List<Object> registered() {
        return List.copyOf(registered);
    }

    public List<Object> unregistered() {
        return List.copyOf(unregistered);
    }
}
