package de.htwsaar.stl.adventara.shared.domain.events;

import de.htwsaar.stl.adventara.shared.domain.DomainEvent;
import java.util.Objects;
import java.util.UUID;

/** Signals that a player's cached guidance display line changed. */
public record GuidanceDisplayStatusChangedEvent(UUID playerId) implements DomainEvent {
    public GuidanceDisplayStatusChangedEvent {
        Objects.requireNonNull(playerId, "playerId");
    }
}
