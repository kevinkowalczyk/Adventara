package io.github.kevinkowalczyk.adventara.quest.domain.events.tracking;

import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerEvent;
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
