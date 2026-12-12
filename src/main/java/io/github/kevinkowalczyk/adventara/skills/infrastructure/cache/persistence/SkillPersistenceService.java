package io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.persistence;

import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerDataPart;
import io.github.kevinkowalczyk.adventara.skills.domain.model.PlayerSkills;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PreparedPlayerDataLoad;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseWorker;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillSnapshot;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.SkillCache;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.database.SkillsDao;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseTransactions;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.exception.DataAccessException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Service responsible for loading, persisting and unloading player skills.
 *
 * <p>Player skills are kept in an in-memory cache while the player is active.
 * This service provides the persistence lifecycle for those cached skills:
 * skills can be loaded from persistent storage when a player joins, saved
 * individually or collectively, and removed from the cache when a player
 * leaves.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SkillPersistenceService implements PlayerDataPart {

    private final SkillCache skillCache;
    private final SkillsDao skillsDao;
    private final DatabaseTransactions transactions;

    private final DatabaseWorker worker;

    /**
     * Loads the skills of the given player from persistent storage into the
     * in-memory cache.
     *
     * @param player the UUID of the player whose skills should be loaded
     * @return a {@link CompletableFuture} that completes when the skills
     *        have been loaded
     */
    public CompletableFuture<Void> loadPlayer(UUID player) {
        return prepareLoad(player).thenAccept(PreparedPlayerDataLoad::apply);
    }

    @Override
    public CompletableFuture<PreparedPlayerDataLoad> prepareLoad(UUID player) {
        return worker.submit(() -> {
            try {
                PlayerSkills skills = skillsDao.getSkills(player);
                return () -> skillCache.putAll(skills);
            } catch (DataAccessException e) {
                log.error(
                        "Failed to load skills for player {}",
                        player,
                        e
                );
                throw e;
            }
        });
    }

    /**
     * Saves the cached skills of the given player to persistent storage.
     *
     * <p>If the player is not currently present in the cache, nothing is
     * persisted. The skills are written in one transaction, so either all of
     * them are stored or none is.</p>
     *
     * @param player the UUID of the player whose skills should be saved
     */
    @Override
    public void savePlayer(UUID player) {
        List<Skill> skills = skillCache.getSkills(player).orElse(null);
        if (skills == null) {
            return;
        }

        List<SkillSnapshot> skillsToSave = skills.stream()
                .map(Skill::snapshot)
                .toList();

        try {
            transactions.inTransaction(() -> skillsDao.saveSkills(
                    player,
                    skillsToSave
            ));
        } catch (DataAccessException e) {
            log.error(
                    "Failed to save skills for player {}",
                    player,
                    e
            );
            throw e;
        }
    }

    /**
     * Saves the cached skills of all currently cached players to persistent
     * storage.
     *
     * <p>This method is intended to be used for periodic or shutdown
     * persistence of all active players. Every cached player is attempted,
     * even if another player fails. After all attempts, accumulated failures
     * are reported through a single runtime exception.</p>
     */
    public void saveAll() {
        worker.call(() -> {
            List<UUID> players = skillCache.getAllCached().stream().map(PlayerSkills::player).toList();
            List<Exception> failures = new ArrayList<>();

            players.forEach(player -> {
                try {
                    savePlayer(player);
                } catch (Exception ex) {
                    log.error(
                            "Failed to save skills for player {}",
                            player,
                            ex
                    );
                    failures.add(ex);
                }
            });

            throwIfAnySaveFailed(failures);
            return null;
        });
    }

    /**
     * Removes the given player and their skills from the in-memory cache.
     *
     * <p>This method does not persist the player's skills before removing
     * them. The caller is therefore responsible for ensuring that any
     * pending changes have been saved beforehand.</p>
     *
     * @param player the UUID of the player to remove from the cache
     */
    @Override
    public void unloadPlayer(UUID player) {
        skillCache.remove(player);
    }

    private void throwIfAnySaveFailed(List<Exception> failures) {
        if (failures.isEmpty()) {
            return;
        }

        IllegalStateException aggregate =
                new IllegalStateException("Failed to save skills for one or more players");
        failures.forEach(aggregate::addSuppressed);
        throw aggregate;
    }
}
