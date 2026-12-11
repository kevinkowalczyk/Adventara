package io.github.kevinkowalczyk.adventara.blocktracker.infrastructure.persistence;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import it.unimi.dsi.fastutil.ints.IntSet;

import java.util.Optional;
import java.util.UUID;

/**
 * Stored placed-block markers per world and chunk. Worlds are addressed by their {@code WorldId};
 * implementations resolve the internal database id themselves.
 */
public interface PlacedBlockRepository {

    Optional<IntSet> find(WorldId world, long chunkKey);

    void save(WorldId world, long chunkKey, IntSet blocks);

    void delete(WorldId world, long chunkKey);

}
