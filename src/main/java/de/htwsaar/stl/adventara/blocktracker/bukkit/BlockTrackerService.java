package de.htwsaar.stl.adventara.blocktracker.bukkit;

import de.htwsaar.stl.adventara.blocktracker.domain.BlockPlacementStatus;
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
     * Classifies a block, returning UNKNOWN until its database load completes.
     */
    BlockPlacementStatus getPlacementStatus(UUID worldId, int chunkX, int chunkZ, int x, int y, int z);

    /**
     * Removes the placed-block marker at the given position.
     *
     * @return the classification before removal; UNKNOWN must not grant natural-block rewards.
     */
    BlockPlacementStatus removeBlock(UUID worldId, int chunkX, int chunkZ, int x, int y, int z);

    /**
     * Registers a world's internal database id for cache lookups.
     */
    void registerWorld(UUID uuid, int worldId);

    /**
     * Asynchronously loads a chunk's saved block data from the database into
     * the cache, unless it is already loaded or a load is already in progress.
     */
    void loadChunk(UUID worldUuid, int chunkX, int chunkZ);

    /** Registers a newly generated chunk with a known empty database base. */
    void initializeEmptyChunk(UUID worldUuid, int chunkX, int chunkZ);

    /**
     * Deactivates a chunk. Unconfirmed changes remain cached until persistence succeeds.
     */
    void unloadChunk(UUID worldUuid, int chunkX, int chunkZ);

    /**
     * Saves all changed chunks. Returns immediately; the actual write
     * happens asynchronously. This method may also be called from the autosave scheduler.
     */
    void saveAll();

    /**
     * Like {@link #saveAll()}, but blocks until all changes have been
     * written, including earlier queued I/O. Shutdown is handled by the persistence coordinator.
     */
    void saveAllBlocking();

}