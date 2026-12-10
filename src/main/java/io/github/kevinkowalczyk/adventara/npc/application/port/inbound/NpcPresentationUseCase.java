package io.github.kevinkowalczyk.adventara.npc.application.port.inbound;

import io.github.kevinkowalczyk.adventara.npc.application.model.NpcPresentationResult;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import java.util.Map;
import java.util.concurrent.CompletionStage;

/**
 * Coordinates asynchronous presentation of NPCs as chunks enter and leave the world.
 * Callers may invoke this service from any thread; the presentation port owns platform dispatch.
 */
public interface NpcPresentationUseCase {

    /**
     * Presents the NPCs defined in a chunk.
     *
     * @param worldName name of the world containing the chunk
     * @param chunkX chunk x coordinate
     * @param chunkZ chunk z coordinate
     * @return actual completion with per-NPC outcomes in deterministic iteration order;
     *         callback execution has no implicit region ownership
     */
    CompletionStage<Map<NpcId, NpcPresentationResult>> initializeChunk(
            String worldName,
            int chunkX,
            int chunkZ
    );

    /**
     * Removes the presentations for NPCs defined in a chunk.
     *
     * @param worldName name of the world containing the chunk
     * @param chunkX chunk x coordinate
     * @param chunkZ chunk z coordinate
     * @return actual completion with per-NPC outcomes in deterministic iteration order;
     *         callback execution has no implicit region ownership
     */
    CompletionStage<Map<NpcId, NpcPresentationResult>> removeChunk(
            String worldName,
            int chunkX,
            int chunkZ
    );

    /**
     * Stops accepting new presentations and removes every NPC this service has coordinated.
     *
     * @return results of the removals, keyed by NPC id, after all in-flight operations finish
     */
    CompletionStage<Map<NpcId, NpcPresentationResult>> shutdown();
}
