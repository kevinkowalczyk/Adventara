package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.exploration.application.port.inbound.StructureDiscoveryRecorder;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Captures player movement as the discovery feature receives it. */
public final class RecordingStructureDiscoveryRecorder implements StructureDiscoveryRecorder {
    private final List<Position> positions = new ArrayList<>();

    @Override
    public void recordPosition(
            UUID player,
            WorldId worldId,
            int chunkX,
            int chunkZ,
            double x,
            double y,
            double z
    ) {
        positions.add(new Position(player, worldId, chunkX, chunkZ, x, y, z));
    }

    public List<Position> positions() {
        return List.copyOf(positions);
    }

    public record Position(
            UUID player,
            WorldId worldId,
            int chunkX,
            int chunkZ,
            double x,
            double y,
            double z
    ) {}
}

