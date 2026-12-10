package io.github.kevinkowalczyk.adventara.exploration.domain.events;

import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerEvent;
import io.github.kevinkowalczyk.adventara.debug.DebuggableEvent;
import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import java.util.Objects;
import java.util.UUID;

/**
 * A player entered a structure for the first time.
 *
 * @param player player who discovered the structure
 * @param world world containing the structure
 * @param type kind of the structure
 * @param structureKey identity of the structure within the world and type
 */
public record StructureDiscoveredEvent(UUID player, WorldId world, StructureType type, long structureKey)
        implements PlayerEvent, DebuggableEvent {
    public StructureDiscoveredEvent {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(type, "type");
    }

    @Override
    public UUID getPlayer() {
        return player;
    }

    @Override
    public String debugDescription() {
        return "player=%s, world=%s, type=%s, structureKey=%d"
                .formatted(player, world, type, structureKey);
    }
}
