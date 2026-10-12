package de.htwsaar.stl.adventara.quest.domain.events.tracking;

import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerEvent;
import java.util.Objects;
import java.util.UUID;

/** Published when a player's guidance-sidebar preference changes. */
public record GuidanceSidebarPreferenceChangedEvent(UUID player) implements PlayerEvent {

    public GuidanceSidebarPreferenceChangedEvent {
        Objects.requireNonNull(player, "player");
    }

    @Override
    public UUID getPlayer() {
        return player;
    }
}
