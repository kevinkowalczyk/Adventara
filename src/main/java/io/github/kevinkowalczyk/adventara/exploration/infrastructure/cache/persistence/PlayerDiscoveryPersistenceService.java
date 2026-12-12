package io.github.kevinkowalczyk.adventara.exploration.infrastructure.cache.persistence;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureDiscovery;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.PlayerDiscoveries;
import io.github.kevinkowalczyk.adventara.exploration.infrastructure.cache.PlayerDiscoveryCache;
import io.github.kevinkowalczyk.adventara.exploration.infrastructure.database.ExplorationDao;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerDataPart;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PreparedPlayerDataLoad;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseTransactions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseWorker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.exception.DataAccessException;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.CompletableFuture;

/**
 * Database-backed persistence for the player discovery cache. Queries execute
 * on the shared database worker, while prepared loads are only applied
 * by the player-data load coordinator after its generation check succeeds.
 * A save writes the discoveries of all worlds of one player in one transaction.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlayerDiscoveryPersistenceService implements PlayerDataPart {

    private final PlayerDiscoveryCache discoveryCache;
    private final ExplorationDao explorationDao;
    private final DatabaseTransactions transactions;

    private final DatabaseWorker worker;

    /** Loads and immediately applies a player's persisted discoveries. */
    public CompletableFuture<Void> loadPlayer(UUID player) {
        return prepareLoad(player).thenAccept(PreparedPlayerDataLoad::apply);
    }

    /**
     * Reads discoveries asynchronously and returns a deferred cache mutation,
     * allowing the player-data coordinator to reject stale login loads.
     */
    @Override
    public CompletableFuture<PreparedPlayerDataLoad> prepareLoad(UUID player) {
        return worker.submit(() -> {
            try {
                PlayerDiscoveries discoveries = explorationDao.getAll(player);
                return () -> discoveryCache.replaceAll(discoveries);
            } catch (Exception e) {
                log.error(
                        "Failed to load discoveries for player {}",
                        player,
                        e
                );
                throw e;
            }
        });
    }

    /**
     * Persists an immutable snapshot of one player's cached discoveries. All worlds are written in one
     * transaction, so either every new discovery of the player is stored or none is.
     */
    @Override
    public void savePlayer(UUID player) {
        Map<WorldId, Set<StructureDiscovery>> discoveries = discoveryCache.getAll(player).byWorld();

        if (discoveries.isEmpty()) {
            return;
        }

        try {
            transactions.inTransaction(() -> {
                for (Map.Entry<WorldId, Set<StructureDiscovery>> entry : discoveries.entrySet()) {
                    explorationDao.insertAll(player, entry.getKey(), entry.getValue());
                }
            });
        } catch (DataAccessException e) {
            log.error(
                    "Failed to save discoveries for player {}",
                    player,
                    e
            );
            throw e;
        }
    }

    /** Saves every player currently present in the discovery cache. */
    public void saveAll() {
        worker.call(() -> {
            List<UUID> players = discoveryCache.getAllCached().stream().map(PlayerDiscoveries::player).toList();
            List<Exception> failures = new ArrayList<>();

            players.forEach(player -> {
                try {
                    savePlayer(player);
                } catch (Exception e) {
                    log.error(
                            "Failed to save discoveries for player {}",
                            player,
                            e
                    );
                    failures.add(e);
                }
            });

            throwIfAnySaveFailed(failures);
            return null;
        });
    }

    /** Removes one player's discovery data from memory without deleting it. */
    @Override
    public void unloadPlayer(UUID player) {
        discoveryCache.remove(player);
    }

    private void throwIfAnySaveFailed(List<Exception> failures) {
        if (failures.isEmpty()) {
            return;
        }

        IllegalStateException aggregate =
                new IllegalStateException("Failed to save discoveries for one or more players");
        failures.forEach(aggregate::addSuppressed);
        throw aggregate;
    }
}
