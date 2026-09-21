package de.htwsaar.stl.questplugin.exploration.infrastructure.database;

import de.htwsaar.stl.questplugin.exploration.domain.model.StructureDiscovery;
import de.htwsaar.stl.questplugin.exploration.domain.model.StructureType;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface ExplorationDao {

    void insertAll(UUID player, UUID worldId, Set<StructureDiscovery> discoveries);

    void insert(UUID player, UUID worldId, StructureDiscovery discovery);

    Optional<StructureDiscovery> get(UUID player, UUID worldId, StructureType type, long structureKey);

    Set<StructureDiscovery> getAll(UUID player, UUID worldId);

}
