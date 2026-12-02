package io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.persistence;

import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDao;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.EncounterCache;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PreparedPlayerDataLoad;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

/** Defers cache publication to the coordinator and never converts failures to empty data. */
@Slf4j
@Service
@RequiredArgsConstructor
public class EncounterPersistenceServiceImpl implements EncounterPersistenceService {
    private final EncounterCache cache;
    private final EncounterDao dao;
    @Qualifier("encounterExecutor")
    private final Executor dbExecutor;

    @Override
    public CompletableFuture<PreparedPlayerDataLoad> prepareLoad(UUID player) {
        Objects.requireNonNull(player, "player");
        return CompletableFuture.supplyAsync(() -> {
            try {
                Map<String, EncounterStatus> statuses = Map.copyOf(dao.readPlayerEncounters(player));
                return () -> cache.putAll(player, statuses);
            } catch (RuntimeException failure) {
                log.error("Failed to load encounter outcomes for player {}", player, failure);
                throw failure;
            }
        }, dbExecutor);
    }

    @Override
    public void savePlayer(UUID player) {
        Objects.requireNonNull(player, "player");
        persist(player, cache.getAll(player));
    }

    @Override
    public void saveAll() {
        CompletableFuture.runAsync(this::persistAll, dbExecutor).join();
    }

    /** Attempts all shutdown snapshots on the database executor before aggregating failures. */
    private void persistAll() {
        List<RuntimeException> failures = new ArrayList<>();
        cache.getAllCached().forEach((player, statuses) -> {
            try {
                persist(player, statuses);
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
