package io.github.kevinkowalczyk.adventara.shared.domain.events;

import io.github.kevinkowalczyk.adventara.shared.domain.DomainEvent;
import java.util.Objects;
import java.util.UUID;

/** Signals that a player's cached guidance display line changed. */
public record GuidanceDisplayStatusChangedEvent(UUID playerId) implements DomainEvent {
    public GuidanceDisplayStatusChangedEvent {
        Objects.requireNonNull(playerId, "playerId");
    }
}
