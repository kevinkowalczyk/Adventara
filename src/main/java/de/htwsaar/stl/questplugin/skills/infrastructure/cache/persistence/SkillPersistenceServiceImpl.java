package de.htwsaar.stl.questplugin.skills.infrastructure.cache.persistence;

import de.htwsaar.stl.questplugin.skills.domain.model.SkillSnapshot;
import de.htwsaar.stl.questplugin.playerdata.persistence.PreparedPlayerDataLoad;
import de.htwsaar.stl.questplugin.skills.infrastructure.cache.SkillCache;
import de.htwsaar.stl.questplugin.skills.infrastructure.database.SkillsDao;
import de.htwsaar.stl.questplugin.skills.domain.model.Skill;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.exception.DataAccessException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Slf4j
@Service
@RequiredArgsConstructor
public class SkillPersistenceServiceImpl implements SkillPersistenceService {

    private final SkillCache skillCache;
    private final SkillsDao skillsDao;

    @Qualifier("skillExecutor")
    private final Executor dbExecutor;

    @Override
    public CompletableFuture<PreparedPlayerDataLoad> prepareLoad(UUID player) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                Map<SkillType, Skill> skills = skillsDao.getSkills(player);
                return () -> skillCache.putAll(player, skills);
            } catch (DataAccessException e) {
                log.error(
                        "Failed to load skills for player {}",
                        player,
                        e
                );
                throw e;
            }
        }, dbExecutor);
    }

    @Override
    public void savePlayer(UUID player) {
        Map<SkillType, Skill> skills = skillCache.getAllCached().get(player);

        if (skills == null) {
            return;
        }

        List<SkillSnapshot> skillsToSave = skills.values().stream()
                .map(Skill::snapshot)
                .toList();

        try {
            skillsDao.saveSkills(
                    player,
                    skillsToSave
            );
        } catch (DataAccessException e) {
            log.error(
                    "Failed to save skills for player {}",
                    player,
                    e
            );
            throw e;
        }
    }

    @Override
    public void saveAll() {
        Map<UUID, Map<SkillType, Skill>> skills = skillCache.getAllCached();
        List<Exception> failures = new ArrayList<>();

        skills.forEach((player, ignored) -> {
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
    }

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
