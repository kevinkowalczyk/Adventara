package de.htwsaar.stl.questplugin.npc;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NpcRepository {

    Optional<NpcDefinition> find(String npcId);

    List<NpcDefinition> findByChunk(UUID worldId, int chunkX, int chunkZ);

    List<NpcDefinition> findAll();

    boolean exists(String npcId);

}
