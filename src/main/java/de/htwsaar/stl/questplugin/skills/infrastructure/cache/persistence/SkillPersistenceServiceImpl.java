package de.htwsaar.stl.questplugin.skills.infrastructure.cache.persistence;

import de.htwsaar.stl.questplugin.skills.infrastructure.cache.SkillCache;
import de.htwsaar.stl.questplugin.skills.infrastructure.database.SkillsDao;
import de.htwsaar.stl.questplugin.skills.domain.model.Skill;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SkillPersistenceServiceImpl implements SkillPersistenceService {

    private final SkillCache skillCache;
    private final SkillsDao skillsDao;

    @Override
    public void loadPlayer(UUID player) {
        Map<SkillType, Skill> skills = skillsDao.getSkills(player);
        skillCache.putAll(player, skills);
    }

    @Override
    public void savePlayer(UUID player) {
        Map<SkillType, Skill> skills = skillCache.getAllCached().get(player);

        if (skills == null) {
            return;
        }

        skillsDao.saveSkills(
                player,
                new HashSet<>(skills.values())
        );
    }

    @Override
    public void saveAll() {
        skillCache.getAllCached().forEach((player, skills) ->
                skillsDao.saveSkills(
                        player,
                        new HashSet<>(skills.values())
                )
        );
    }

    @Override
    public void unloadPlayer(UUID player) {
        skillCache.remove(player);
    }
}