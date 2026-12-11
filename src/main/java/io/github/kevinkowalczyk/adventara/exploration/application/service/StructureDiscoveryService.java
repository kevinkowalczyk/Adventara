package io.github.kevinkowalczyk.adventara.exploration.application.service;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.exploration.application.port.outbound.DiscoveryStore;
import io.github.kevinkowalczyk.adventara.exploration.application.port.outbound.StructureLocationStore;
import io.github.kevinkowalczyk.adventara.exploration.application.port.inbound.StructureDiscoveryRecorder;
import io.github.kevinkowalczyk.adventara.exploration.domain.events.StructureDiscoveredEvent;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureDiscovery;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureLocation;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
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
    public void recordPosition(UUID player, WorldId worldId, int chunkX, int chunkZ,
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

    private void discover(UUID player, WorldId worldId, StructureLocation structure) {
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
