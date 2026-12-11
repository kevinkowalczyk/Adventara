package io.github.kevinkowalczyk.adventara.encounters.domain.events;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerEvent;
import java.util.Objects;
import java.util.UUID;

/** An explicit NPC dialogue confirmation; it does not itself represent a running encounter. */
public record EncounterStartRequestedEvent(UUID player, NpcId npcId, EncounterId encounterId)
        implements PlayerEvent {
    public EncounterStartRequestedEvent {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(npcId, "npcId");
        Objects.requireNonNull(encounterId, "encounterId");
    }

    @Override
    public UUID getPlayer() {
        return player;
    }
}
