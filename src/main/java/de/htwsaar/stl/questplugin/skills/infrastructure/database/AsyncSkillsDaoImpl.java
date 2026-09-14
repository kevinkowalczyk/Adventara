package de.htwsaar.stl.questplugin.skills.infrastructure.database;

import de.htwsaar.stl.questplugin.skills.domain.model.Skill;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillSnapshot;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Repository
@RequiredArgsConstructor
public class AsyncSkillsDaoImpl implements AsyncSkillsDao {

    private final SkillsDao skillsDao;
    @Qualifier("skillExecutor")
    private final Executor dbExecutor;

    @Override
    public CompletableFuture<Map<SkillType, Skill>> getSkills(UUID player) {
        return CompletableFuture.supplyAsync(
                () -> skillsDao.getSkills(player),
                dbExecutor
        );
    }

    @Override
    public CompletableFuture<Optional<Skill>> getSkill(UUID player, SkillType skillType) {
        return CompletableFuture.supplyAsync(
                () -> skillsDao.getSkill(player, skillType),
                dbExecutor
        );
    }

    @Override
    public CompletableFuture<Void> saveSkills(UUID player, Collection<SkillSnapshot> abilities) {
        List<SkillSnapshot> snapshots = List.copyOf(abilities);
        return CompletableFuture.runAsync(
                () -> skillsDao.saveSkills(player, snapshots),
                dbExecutor
        );
    }
}
