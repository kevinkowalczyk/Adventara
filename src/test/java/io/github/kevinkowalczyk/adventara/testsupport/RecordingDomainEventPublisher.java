package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import io.github.kevinkowalczyk.adventara.shared.domain.DomainEvent;
import java.util.ArrayList;
import java.util.List;

/** Keeps published events in order so tests can assert on them. */
public final class RecordingDomainEventPublisher implements DomainEventPublisher {

    private final List<DomainEvent> events = new ArrayList<>();

    @Override
    public void publish(DomainEvent event) {
        events.add(event);
    }

    public List<DomainEvent> events() {
        return List.copyOf(events);
    }

    public <T extends DomainEvent> List<T> eventsOf(Class<T> type) {
        return events.stream().filter(type::isInstance).map(type::cast).toList();
    }

    public void clear() {
        events.clear();
    }
}
