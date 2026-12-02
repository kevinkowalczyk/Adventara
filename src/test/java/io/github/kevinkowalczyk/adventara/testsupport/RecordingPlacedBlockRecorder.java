package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.blocktracker.application.port.inbound.PlacedBlockRecorder;
import io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPlacementStatus;
import io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPosition;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Set-backed placed-block recorder for adapter event tests. */
public final class RecordingPlacedBlockRecorder implements PlacedBlockRecorder {
    private final Set<BlockPosition> placed = new HashSet<>();
    private final List<BlockPosition> placedCalls = new ArrayList<>();
    private final List<BlockPosition> brokenCalls = new ArrayList<>();
    private final List<Movement> movements = new ArrayList<>();
    private boolean movementKnown = true;

    @Override
    public void placed(BlockPosition position) {
        placed.add(position);
        placedCalls.add(position);
    }

    @Override
    public BlockPlacementStatus broken(BlockPosition position) {
        brokenCalls.add(position);
        return placed.remove(position) ? BlockPlacementStatus.PLACED : BlockPlacementStatus.NATURAL;
    }

    @Override
    public boolean moved(Collection<BlockPosition> sources, int dx, int dy, int dz) {
        List<BlockPosition> snapshot = List.copyOf(sources);
        movements.add(new Movement(snapshot, dx, dy, dz));
        if (!movementKnown) {
            return false;
        }
        Set<BlockPosition> moved = snapshot.stream().filter(placed::contains)
                .collect(java.util.stream.Collectors.toSet());
        placed.removeAll(moved);
        moved.stream().map(source -> source.offset(dx, dy, dz)).forEach(placed::add);
        return true;
    }

    public void movementKnown(boolean known) {
        movementKnown = known;
    }

    public List<BlockPosition> placedCalls() {
        return List.copyOf(placedCalls);
    }

    public List<BlockPosition> brokenCalls() {
        return List.copyOf(brokenCalls);
    }

    public List<Movement> movements() {
        return List.copyOf(movements);
    }

    public boolean isPlaced(BlockPosition position) {
        return placed.contains(position);
    }

    public record Movement(List<BlockPosition> sources, int dx, int dy, int dz) {
        public Movement {
            sources = List.copyOf(sources);
        }
    }
}
