package io.github.kevinkowalczyk.adventara.encounters.domain.events;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterSession;
import io.github.kevinkowalczyk.adventara.shared.domain.DomainEvent;
import java.util.Objects;

/**
 * Reports a committed reservation or successful release using a detached session snapshot.
 * Observers must not block and must dispatch platform operations to their owning scheduler.
 * Concurrent delivery can be stale; consumers must identify sessions by UUID, not definition ID.
 */
public record EncounterSessionLifecycleEvent(EncounterSession session, Type type)
        implements DomainEvent {
    public EncounterSessionLifecycleEvent {
        Objects.requireNonNull(session, "session");
        Objects.requireNonNull(type, "type");
    }

    public enum Type {
        /** The reservation exists; spawning may not have started or succeeded yet. */
        RESERVED,
        /** No owned entities remain and the reservation was released. */
        RELEASED
    }
}
