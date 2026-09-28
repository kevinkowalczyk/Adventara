package de.htwsaar.stl.adventara.exploration.infrastructure.events;

import de.htwsaar.stl.adventara.debug.DebuggableEvent;
import de.htwsaar.stl.adventara.exploration.domain.model.StructureType;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerEvent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

/**
 * Published once when a player enters a structure they have not discovered in
 * that world before. Quest progress listeners may consume this event without
 * depending on Bukkit movement or chunk APIs.
 */
@Getter
@RequiredArgsConstructor
public class StructureDiscoveredEvent implements PlayerEvent, DebuggableEvent {

    private final UUID player;
    private final UUID world;
    private final StructureType type;
    private final long structureKey;

    @Override
    public String debugDescription() {
        return "player=%s, world=%s, type=%s, structureKey=%d"
                .formatted(player, world, type, structureKey);
    }
}
