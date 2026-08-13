package de.htwsaar.stl.questplugin.minecraft.tracker;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import org.springframework.stereotype.Component;

@Component
public class BlockTrackerServiceImpl implements BlockTrackerService {

    // TODO: add PersistentDataContainer (PDC) to save placedBlocks
    private final Long2ObjectMap<IntSet> blocksByChunk =
            new Long2ObjectOpenHashMap<>();

    @Override
    public void addBlock(int chunkX, int chunkZ, int x, int y, int z) {
        long chunkKey = getChunkKey(chunkX, chunkZ);
        int blockIndex = encode(x & 0xF, y, z & 0xF);

        blocksByChunk
                .computeIfAbsent(chunkKey, k -> new IntOpenHashSet())
                .add(blockIndex);
    }

    @Override
    public boolean isPlacedBlock(int chunkX, int chunkZ, int x, int y, int z) {
        long chunkKey = getChunkKey(chunkX, chunkZ);

        IntSet blocks = blocksByChunk.get(chunkKey);
        int blockIndex = encode(x & 0xF, y, z & 0xF);

        return blocks != null && blocks.contains(blockIndex);
    }

    @Override
    public boolean removeBlock(int chunkX, int chunkZ, int x, int y, int z) {
        long chunkKey = getChunkKey(chunkX, chunkZ);

        IntSet blocks = blocksByChunk.get(chunkKey);
        int blockIndex = encode(x & 0xF, y, z & 0xF);

        return blocks != null && blocks.remove(blockIndex);
    }

    private static int encode(int x, int y, int z) {
        return (y << 8) | (z << 4) | x;
    }

    private static long getChunkKey(int chunkX, int chunkZ) {
        return (long) chunkX & 0xFFFFFFFFL
                | ((long) chunkZ & 0xFFFFFFFFL) << 32;
    }
}