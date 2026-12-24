package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerDataPart;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PreparedPlayerDataLoad;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * One feature's share of player data whose loads and saves the test controls.
 *
 * <p>Loads complete immediately unless the test holds or fails them. Every load gets a number
 * (1, 2, ...) so a test can check which load reached the cache:</p>
 * <pre>
 * HeldLoad first = part.holdNextLoad();   // load 1 waits for the test
 * ... start load 1 and load 2 ...
 * first.complete();
 * assertThat(part.appliedLoads()).containsExactly(2);
 * </pre>
 */
public final class FakePlayerDataPart implements PlayerDataPart {

    private final Queue<CompletableFuture<PreparedPlayerDataLoad>> scriptedLoads = new ArrayDeque<>();
    private final Queue<Runnable> scriptedSaves = new ArrayDeque<>();
    private final List<Integer> appliedLoads = new ArrayList<>();
    private final Set<UUID> failingSaves = new HashSet<>();
    private int loadsStarted;
    private int saves;
    private int unloads;
    private int failedLoadNotifications;

    // ------------------------------------------------------------ scripting

    /** The next load waits until the test completes or fails the returned handle. */
    public HeldLoad holdNextLoad() {
        CompletableFuture<PreparedPlayerDataLoad> held = new CompletableFuture<>();
        scriptedLoads.add(held);
        return new HeldLoad(held, loadsStarted + scriptedLoads.size());
    }

    /** The next load fails as if the database were unavailable. */
    public void failNextLoad() {
        scriptedLoads.add(CompletableFuture.failedFuture(new IllegalStateException("database unavailable")));
    }

    /** The next save throws as if the database were unavailable. */
    public void failNextSave() {
        scriptedSaves.add(() -> {
            throw new IllegalStateException("database unavailable");
        });
    }

    /** Every save of this player throws. */
    public void failSavesOf(UUID player) {
        failingSaves.add(player);
    }

    /** Runs the action while the next save is writing, e.g. to change data concurrently. */
    public void duringNextSave(Runnable action) {
        scriptedSaves.add(action);
    }

    // ------------------------------------------------------------ PlayerDataPart

    @Override
    public CompletableFuture<PreparedPlayerDataLoad> prepareLoad(UUID player) {
        int loadNumber = ++loadsStarted;
        CompletableFuture<PreparedPlayerDataLoad> scripted = scriptedLoads.poll();
        if (scripted != null) {
            return scripted;
        }
        return CompletableFuture.completedFuture(() -> appliedLoads.add(loadNumber));
    }

    @Override
    public void savePlayer(UUID player) {
        if (failingSaves.contains(player)) {
            throw new IllegalStateException("database unavailable");
        }
        Runnable scripted = scriptedSaves.poll();
        if (scripted != null) {
            scripted.run();
        }
        saves++;
    }

    @Override
    public void saveAll() {
        throw new UnsupportedOperationException("The player-data lifecycle saves player by player");
    }

    @Override
    public void unloadPlayer(UUID player) {
        unloads++;
    }

    @Override
    public void loadFailed(UUID player) {
        failedLoadNotifications++;
    }

    // ------------------------------------------------------------ observations

    /** Numbers of the loads whose data reached the cache, in publication order. */
    public List<Integer> appliedLoads() {
        return List.copyOf(appliedLoads);
    }

    /** Whether any load reached the cache. */
    public boolean isLoaded() {
        return !appliedLoads.isEmpty();
    }

    /** Number of loads started so far, whether they complete or are held. */
    public int loadsStarted() {
        return loadsStarted;
    }

    /** How many saves finished without throwing. */
    public int saves() {
        return saves;
    }

    /** Whether the cache was unloaded at least once. */
    public boolean isUnloaded() {
        return unloads > 0;
    }

    /** How often the lifecycle reported a failed load of the current login. */
    public int failedLoadNotifications() {
        return failedLoadNotifications;
    }

    /** A load that waits for the test. */
    public final class HeldLoad {

        private final CompletableFuture<PreparedPlayerDataLoad> future;
        private final int loadNumber;

        private HeldLoad(CompletableFuture<PreparedPlayerDataLoad> future, int loadNumber) {
            this.future = future;
            this.loadNumber = loadNumber;
        }

        public void complete() {
            future.complete(() -> appliedLoads.add(loadNumber));
        }

        public void fail() {
            future.completeExceptionally(new IllegalStateException("database unavailable"));
        }
    }
}
