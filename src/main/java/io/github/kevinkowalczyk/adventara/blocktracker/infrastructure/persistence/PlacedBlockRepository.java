package io.github.kevinkowalczyk.adventara.blocktracker.infrastructure.persistence;

import it.unimi.dsi.fastutil.ints.IntSet;

import java.util.Optional;
import java.util.UUID;

/**
 * Stored placed-block markers per world and chunk. Worlds are addressed by their UUID;
 * implementations resolve the internal database id themselves.
 */
public interface PlacedBlockRepository {

    Optional<IntSet> find(UUID world, long chunkKey);

    void save(UUID world, long chunkKey, IntSet blocks);

    void delete(UUID world, long chunkKey);

}
