package de.htwsaar.stl.questplugin.minecraft.tracker.block;

import org.bukkit.event.world.ChunkLoadEvent;

import java.util.UUID;

/**
 * Tracks player-placed/removed blocks per world and chunk, cached in
 * memory and persisted asynchronously.
 *
 * <p>All methods must be called from the Bukkit main thread unless
 * stated otherwise.
 */
public interface BlockTrackerService {

    /**
     * Initializes tracking for chunks that were already loaded when the plugin started
     * and whose {@link ChunkLoadEvent} may therefore have been missed.
     */
    void initialize();

    /**
     * Marks the block at the given position as placed by a player.
     */
    void addBlock(UUID worldId, int chunkX, int chunkZ, int x, int y, int z);

    /**
     * Checks whether the block at the given position is marked as placed.
     */
    boolean isPlacedBlock(UUID worldId, int chunkX, int chunkZ, int x, int y, int z);

    /**
     * Removes the placed-block marker at the given position.
     *
     * @return {@code true} if the block was previously marked as placed.
     */
    boolean removeBlock(UUID worldId, int chunkX, int chunkZ, int x, int y, int z);

    /**
     * Registers a world's internal database id for cache lookups.
     */
    void registerWorld(UUID uuid, int worldId);

    /**
     * Asynchronously loads a chunk's saved block data from the database into
     * the cache, unless it is already loaded or a load is already in progress.
     */
    void loadChunk(UUID worldUuid, int chunkX, int chunkZ);

    /**
     * Removes a chunk from the cache, saving it asynchronously first if it
     * has unsaved changes.
     */
    void unloadChunk(UUID worldUuid, int chunkX, int chunkZ);

    /**
     * Saves all changed chunks. Returns immediately; the actual write
     * happens asynchronously.
     */
    void saveAll();

    /**
     * Like {@link #saveAll()}, but blocks until all changes have been
     * written. Intended for use during plugin shutdown.
     */
    void saveAllBlocking();

}