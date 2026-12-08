package io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.persistence;

import io.github.kevinkowalczyk.adventara.playerdata.persistence.PreparedPlayerDataLoad;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseWorker;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillSnapshot;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.SkillCache;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.database.SkillsDao;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.exception.DataAccessException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class SkillPersistenceServiceImpl implements SkillPersistenceService {

    private final SkillCache skillCache;
    private final SkillsDao skillsDao;

    private final DatabaseWorker worker;

    @Override
    public CompletableFuture<PreparedPlayerDataLoad> prepareLoad(UUID player) {
        return worker.submit(() -> {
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
        });
    }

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
        worker.call(() -> {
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
            return null;
        });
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
