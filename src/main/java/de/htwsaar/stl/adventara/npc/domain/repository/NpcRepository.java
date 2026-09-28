package de.htwsaar.stl.adventara.npc.domain.repository;

import de.htwsaar.stl.adventara.npc.domain.model.NpcDefinition;

import java.util.List;
import java.util.Optional;

public interface NpcRepository {

    Optional<NpcDefinition> find(String npcId);

    List<NpcDefinition> findByChunk(String worldId, int chunkX, int chunkZ);

    List<NpcDefinition> findAll();

    boolean exists(String npcId);

}