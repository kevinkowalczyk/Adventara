package de.htwsaar.stl.questplugin.minecraft.tracker.block.database;

import it.unimi.dsi.fastutil.ints.IntSet;

import java.util.Optional;

public interface BlockTrackerRepository {

    Optional<IntSet> find(int worldId, long chunkKey);

    void save(int worldId, long chunkKey, IntSet blocks);

    void delete(int worldId, long chunkKey);

}