package io.github.kevinkowalczyk.adventara.npc.application.port.outbound;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import java.util.List;
import java.util.Optional;

/** Immutable catalogue of the configured NPCs, loaded once at startup. */
public interface NpcDefinitionSource {
    /** @return the NPC, or empty for unknown IDs and {@code null} */
    Optional<NpcDefinition> find(NpcId npcId);

    /**
     * @param worldName world the NPCs stand in
     * @param chunkX chunk X coordinate
     * @param chunkZ chunk Z coordinate
     * @return the NPCs standing in the chunk in file order, empty for unknown worlds or chunks
     */
    List<NpcDefinition> findByChunk(String worldName, int chunkX, int chunkZ);

    /** @return all NPCs */
    List<NpcDefinition> all();
}
