package io.github.kevinkowalczyk.adventara.playerdata.persistence;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * One feature's share of a player's persistent data, as seen by the player-data lifecycle.
 *
 * <p>The lifecycle loads, saves and unloads every part together. Preparing a load reads from the
 * database without touching caches; the returned {@link PreparedPlayerDataLoad} is applied later,
 * only if the login it was prepared for is still current. Saving and unloading run on the
 * shared database worker in the player's operation queue.</p>
 */
public interface PlayerDataPart {

    /** Reads the player's data without publishing it to the in-memory cache. */
    CompletableFuture<PreparedPlayerDataLoad> prepareLoad(UUID player);

    /** Persists the player's cached data; throws if the data could not be written. */
    void savePlayer(UUID player);

    /**
     * Persists the cached data of every player; used by plugin shutdown only, after all
     * {@code PlayerSessionEndParticipant}s have finished. Every player is attempted; throws if any
     * of them could not be written. The order in which parts are saved must not matter.
     */
    void saveAll();

    /** Removes the player's data from memory without deleting it from the database. */
    void unloadPlayer(UUID player);

    /** Called for the current login before its load is queued; no-op unless a part tracks it. */
    default void beginLoad(UUID player) {
    }

    /** Called for the current login when its load failed; no-op unless a part tracks it. */
    default void loadFailed(UUID player) {
    }
}
