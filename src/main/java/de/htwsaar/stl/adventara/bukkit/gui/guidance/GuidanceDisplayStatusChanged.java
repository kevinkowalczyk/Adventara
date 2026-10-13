package de.htwsaar.stl.adventara.bukkit.gui.guidance;

import de.htwsaar.stl.adventara.shared.domain.DomainEvent;
import java.util.Objects;
import java.util.UUID;

/** Signals that a player's cached guidance display line changed. */
public record GuidanceDisplayStatusChanged(UUID playerId) implements DomainEvent {
    public GuidanceDisplayStatusChanged {
        Objects.requireNonNull(playerId, "playerId");
    }
}
