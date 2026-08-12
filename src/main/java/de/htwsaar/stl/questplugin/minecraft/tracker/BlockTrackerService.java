package de.htwsaar.stl.questplugin.minecraft.tracker;

public interface BlockTrackerService {

    void addBlock(int chunkX, int chunkZ, int x, int y, int z);

    boolean isPlacedBlock(int chunkX, int chunkZ, int x, int y, int z);

    boolean removeBlock(int chunkX, int chunkZ, int x, int y, int z);

}