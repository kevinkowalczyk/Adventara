package de.htwsaar.stl.questplugin.skills.domain.progression;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.playerdata.cache.PlayerDataCache;
import de.htwsaar.stl.questplugin.skills.infrastructure.cache.SkillCache;
import de.htwsaar.stl.questplugin.skills.domain.model.LevelUpResult;
import de.htwsaar.stl.questplugin.skills.domain.model.Skill;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import de.htwsaar.stl.questplugin.skills.domain.model.XpSource;
import de.htwsaar.stl.questplugin.skills.domain.ability.AbilityService;
import de.htwsaar.stl.questplugin.events.abilities.ExperienceGainEvent;
import de.htwsaar.stl.questplugin.events.abilities.LevelUpEvent;
import de.htwsaar.stl.questplugin.skills.domain.progression.experience.ExperienceCurve;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
public class SkillProgressionServiceImpl implements SkillProgressionService {

    private final PlayerDataCache playerDataCache;
    private final ExperienceCurve experienceCurve;
    private final AbilityService abilityService;
    private final SkillCache skillCache;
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
                    // if skill doesn't exist yet, create it and save it to cache
                    Skill newSkill = new Skill(skillType);
                    skillCache.saveSkill(player, newSkill);
                    return newSkill;
                });

        LevelUpResult result = skill.addExperience(finalAmount, experienceCurve);
        playerDataCache.markDirty(player);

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
}
