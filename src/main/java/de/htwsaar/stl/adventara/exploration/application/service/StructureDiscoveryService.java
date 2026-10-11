package de.htwsaar.stl.adventara.exploration.application.service;

import de.htwsaar.stl.adventara.exploration.application.port.DiscoveryStore;
import de.htwsaar.stl.adventara.exploration.application.port.StructureLocationStore;
import de.htwsaar.stl.adventara.exploration.application.port.inbound.StructureDiscoveryRecorder;
import de.htwsaar.stl.adventara.exploration.domain.events.StructureDiscoveredEvent;
import de.htwsaar.stl.adventara.exploration.domain.model.StructureDiscovery;
import de.htwsaar.stl.adventara.exploration.domain.model.StructureLocation;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Turns player positions into discoveries of the structures indexed for the current chunk. */
@Service
@RequiredArgsConstructor
public class StructureDiscoveryService implements StructureDiscoveryRecorder {
    private final StructureLocationStore structures;
    private final DiscoveryStore discoveries;
    private final DomainEventPublisher events;

    @Override
    public void recordPosition(UUID player, UUID worldId, int chunkX, int chunkZ,
                               double x, double y, double z) {
        Set<StructureLocation> inChunk = structures.getStructures(worldId, chunkX, chunkZ);
        if (inChunk.isEmpty()) {
            return;
        }
        for (StructureLocation structure : inChunk) {
            if (structure.contains(x, y, z)) {
                discover(player, worldId, structure);
            }
        }
    }

    private void discover(UUID player, UUID worldId, StructureLocation structure) {
        boolean added = discoveries.add(player, worldId,
                new StructureDiscovery(structure.type(), structure.structureKey()));
        if (!added) {
            return;
        }
        discoveries.markDirty(player);
        events.publish(new StructureDiscoveredEvent(
                player, worldId, structure.type(), structure.structureKey()));
    }
}
