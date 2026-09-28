package de.htwsaar.stl.adventara.blocktracker.infrastructure.persistence;

import it.unimi.dsi.fastutil.ints.IntSet;

import java.util.Optional;

public interface BlockTrackerRepository {

    Optional<IntSet> find(int worldId, long chunkKey);

    void save(int worldId, long chunkKey, IntSet blocks);

    void delete(int worldId, long chunkKey);

}