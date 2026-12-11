package io.github.kevinkowalczyk.adventara.encounters.application.port.inbound;

import io.github.kevinkowalczyk.adventara.encounters.application.model.EncounterStartResult;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import java.util.UUID;
import java.util.concurrent.CompletionStage;

/** Starts encounters for players. */
public interface EncounterStartUseCase {
    /**
     * Reserves the encounter and begins spawning its first wave.
     *
     * @param playerId player who starts the encounter
     * @param npcId NPC that offered the encounter
     * @param encounterId configured encounter
     * @return completes with the start result once the first wave is spawned or the start failed
     */
    CompletionStage<EncounterStartResult> start(UUID playerId, NpcId npcId, EncounterId encounterId);

    /**
     * Starts the encounter without waiting and reports the result, including unexpected
     * failures as {@link EncounterStartResult#FAILED}, to the player through the start feedback.
     */
    void requestStart(UUID playerId, NpcId npcId, EncounterId encounterId);
}
