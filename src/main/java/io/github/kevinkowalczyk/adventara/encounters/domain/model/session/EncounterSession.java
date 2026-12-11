package io.github.kevinkowalczyk.adventara.encounters.domain.model.session;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Immutable snapshot of one player's encounter and its currently owned entities. */
public record EncounterSession(
        UUID id,
        UUID playerId,
        NpcId npcId,
        EncounterId encounterId,
        EncounterSessionState state,
        Set<UUID> entityIds,
        EncounterWaveProgress wave
) {
    public EncounterSession {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(npcId, "npcId");
        Objects.requireNonNull(encounterId, "encounterId");
        Objects.requireNonNull(state, "state");
        entityIds = Set.copyOf(entityIds);
        Objects.requireNonNull(wave, "wave");
    }
}
