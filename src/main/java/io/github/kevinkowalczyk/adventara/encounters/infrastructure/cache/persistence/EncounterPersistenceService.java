package io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.persistence;

import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDao;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.PlayerEncounterStatuses;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.EncounterCache;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerDataPart;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PreparedPlayerDataLoad;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseWorker;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/** Defers cache publication to the coordinator and never converts failures to empty data. */
@Slf4j
@Service
@RequiredArgsConstructor
public class EncounterPersistenceService implements PlayerDataPart {
    private final EncounterCache cache;
    private final EncounterDao dao;
    private final DatabaseWorker worker;

    /**
     * Reads statuses on the shared database worker without changing the cache.
     * The player-data coordinator applies the result only to the current login generation.
     *
     * @param player the player whose persisted outcomes should be loaded
     * @return the deferred cache update; exceptional when reading fails
     */
    @Override
    public CompletableFuture<PreparedPlayerDataLoad> prepareLoad(UUID player) {
        Objects.requireNonNull(player, "player");
        return worker.submit(() -> {
            try {
                Map<String, EncounterStatus> statuses = Map.copyOf(dao.readPlayerEncounters(player));
                return () -> cache.putAll(new PlayerEncounterStatuses(player, statuses));
            } catch (RuntimeException failure) {
                log.error("Failed to load encounter outcomes for player {}", player, failure);
                throw failure;
            }
        });
    }

    /**
     * Saves an immutable snapshot synchronously on the caller's database execution context.
     * Cache entries and shared dirty tracking remain unchanged on failure.
     *
     * @param player the player whose cached outcomes should be persisted
     * @throws RuntimeException if persistence fails
     */
    @Override
    public void savePlayer(UUID player) {
        Objects.requireNonNull(player, "player");
        persist(player, cache.getAll(player).statuses());
    }

    /**
     * Saves all cached snapshots during shutdown, attempting every player before reporting
     * aggregated failures. Database work runs on the encounter executor; this method waits
     * for completion and must only be called from the shutdown path, not a gameplay task.
     *
     * @throws java.util.concurrent.CompletionException if shutdown persistence fails
     */
    public void saveAll() {
        worker.call(() -> {
            persistAll();
            return null;
        });
    }

    /** Attempts all shutdown snapshots on the database worker before aggregating failures. */
    private void persistAll() {
        List<RuntimeException> failures = new ArrayList<>();
        cache.getAllCached().forEach(snapshot -> {
            try {
                persist(snapshot.player(), snapshot.statuses());
            } catch (RuntimeException failure) {
                failures.add(failure);
            }
        });
        if (!failures.isEmpty()) {
            IllegalStateException aggregate =
                    new IllegalStateException("Failed to save encounter outcomes for some players");
            failures.forEach(aggregate::addSuppressed);
            throw aggregate;
        }
    }

    /**
     * Removes cached outcomes after the coordinator has checked save success and generation.
     * This method does not save data or clear shared dirty tracking.
     *
     * @param player the player whose cache entries should be removed
     */
    @Override
    public void unloadPlayer(UUID player) {
        cache.remove(Objects.requireNonNull(player, "player"));
    }

    /** Reports the failing player and propagates the error without discarding cached data. */
    private void persist(UUID player, Map<String, EncounterStatus> statuses) {
        try {
            dao.savePlayer(player, statuses);
        } catch (RuntimeException failure) {
            log.error("Failed to save encounter outcomes for player {}", player, failure);
            throw failure;
        }
    }
}
