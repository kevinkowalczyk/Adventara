package io.github.kevinkowalczyk.adventara.playerdata.lifecycle;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Loads, saves and removes the data of all {@link PlayerDataPart}s of a player.
 * The login sequence is described in {@code docs/architecture/playerdata/lifecycle.md}.
 */
public interface PlayerDataPersistenceService {

    /**
     * Loads a pending login's data into the caches, then runs {@code reconcile} behind it in the
     * player's queue while the login is still current.
     *
     * <p>Reconcile is passed in because persistence must not depend on the quest, campaign and
     * achievement ports; the loader supplies that work. A failing reconcile fails the future but
     * does not mark the login failed.</p>
     *
     * @param session the pending login started by {@link PlayerLoadCoordinator#beginPendingSession}
     * @param reconcile work to run after the data was published, on the database executor
     * @return {@code true} if the data was published and the login is still current after
     *         reconcile; {@code false} if a newer login or an abandon won meanwhile
     */
    CompletableFuture<Boolean> load(PlayerLoadCoordinator.Session session, Runnable reconcile);

    /**
     * Queues the unload of an abandoned login behind its running load. Unsaved
     * data of an earlier login stays cached until a save succeeds.
     *
     * @param session a login that {@link PlayerLoadCoordinator#abandon} took offline
     */
    CompletableFuture<Void> unloadAbandoned(PlayerLoadCoordinator.Session session);

    /** Saves all dirty players; completes after all scheduled saves have finished. */
    CompletableFuture<Void> saveDirtyPlayers();

    /**
     * Saves all cached data of the player.
     *
     * @param player the player whose data should be saved
     * @return {@code true} if every part was saved; {@code false} keeps the player dirty
     */
    CompletableFuture<Boolean> save(UUID player);

    /**
     * Removes all cached data of the player without saving it first.
     *
     * @param player the player whose data should be removed
     */
    void remove(UUID player);

    /**
     * Saves the player's data if it is dirty, then removes it from the caches. Data stays cached if
     * the save fails.
     *
     * @param player the player whose data should be saved and removed
     */
    CompletableFuture<Void> saveAndRemove(UUID player);

}
