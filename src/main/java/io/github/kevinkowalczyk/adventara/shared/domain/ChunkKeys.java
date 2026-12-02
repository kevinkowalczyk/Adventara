package io.github.kevinkowalczyk.adventara.shared.domain;

public final class ChunkKeys {
    private ChunkKeys() {}

    public static long of(int chunkX, int chunkZ) {
        return (long) chunkX & 0xFFFFFFFFL | ((long) chunkZ & 0xFFFFFFFFL) << 32;
    }

    public static int chunkCoord(double blockCoord) {
        return (int) Math.floor(blockCoord) >> 4;
    }
}