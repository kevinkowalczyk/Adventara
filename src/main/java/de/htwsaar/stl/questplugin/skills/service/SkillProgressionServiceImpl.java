package de.htwsaar.stl.questplugin.skills.service;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.skills.cache.SkillCache;
import de.htwsaar.stl.questplugin.skills.database.SkillsDao;
import de.htwsaar.stl.questplugin.skills.model.*;
import de.htwsaar.stl.questplugin.skills.abilities.AbilityService;
import de.htwsaar.stl.questplugin.events.abilities.ExperienceGainEvent;
import de.htwsaar.stl.questplugin.events.abilities.LevelUpEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.*;

import java.util.concurrent.Executor;

@Service
@RequiredArgsConstructor
public class SkillProgressionServiceImpl implements SkillProgressionService {

    @Qualifier("skillExecutor")
    private final Executor dbExecutor;
    private final AbilityService abilityService;
    private final SkillCache skillCache;
    private final SkillsDao skillsDao;
    private final EventBus eventBus;

    // TODO: use doubles for Experience instead of integer.
    @Override
    public void addExperience(UUID player, int amount, SkillType skillType, XpSource source) {

        double multiplier = abilityService.getXpMultiplier(
                skillType,
                getLevel(player, skillType)
        );

        if (multiplier < 1.0) {
            multiplier = 1.0;
        }

        int finalAmount = (int) Math.round(
                amount * multiplier
        );

        Skill skill = skillCache.getSkill(player, skillType)
                .orElseGet(() -> {
                    Skill newSkill = new Skill(skillType);
                    skillCache.saveSkill(player, newSkill);
                    return newSkill;
                });

        LevelUpResult result = skill.addExperience(finalAmount);

        eventBus.post(
                new ExperienceGainEvent(player, finalAmount , skillType, source, result)
        );

        if (result.leveledUp()) {
            eventBus.post(new LevelUpEvent(
                    player,
                    skillType,
                    result.newLevel() - result.levelsGained(),
                    result.newLevel())
            );
        }
    }

    @Override
    public List<Skill> getSkills(UUID player) {
        List<Skill> skills = new ArrayList<>();

        for (SkillType type : SkillType.values()) {
            skillCache.getSkill(player, type).ifPresent(skills::add);
        }

        return skills;
    }

    @Override
    public int getLevel(UUID player, SkillType skillType) {
        return skillCache.getSkill(player, skillType)
                .orElseGet(() -> new Skill(skillType))
                .getAbilityLevel();
    }

    @Override
    public void changeLevel(UUID player, SkillType skillType, int level) {
        Skill cached = skillCache.getSkill(player, skillType)
                .orElse(null);

        if (cached != null) {
            cached.setLevel(level);
            return;
        }

        dbExecutor.execute(() -> {
            Skill loadedSkill = skillsDao.getSkill(player, skillType)
                    .orElseGet(() -> new Skill(
                            1, 0, skillType)
                    );
            loadedSkill.setLevel(level);
            skillsDao.saveSkills(player, Set.of(loadedSkill));
        });
    }

    @Override
    public void saveAll() {
        skillCache.getAllCached().forEach((player, abilityByType) ->
                skillsDao.saveSkills(player, new HashSet<>(abilityByType.values())));
    }

    @Override
    public void loadPlayer(UUID player) {
        Map<SkillType, Skill> loaded = skillsDao.getSkills(player);
        skillCache.putAll(player, loaded);
    }

    @Override
    public void removePlayerAndSave(UUID player) {
        Map<SkillType, Skill> abilities = skillCache.remove(player);

        if (abilities == null) {
            return;
        }

        skillsDao.saveSkills(player, new HashSet<>(abilities.values()));
    }
}