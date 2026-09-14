package de.htwsaar.stl.questplugin.skills.domain.progression;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.playerdata.cache.PlayerDataCache;
import de.htwsaar.stl.questplugin.events.abilities.AbilityUpgradeEvent;
import de.htwsaar.stl.questplugin.skills.domain.ability.AbilityRegistry;
import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityType;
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
    private final AbilityRegistry abilityRegistry;
    private final ExperienceCurve experienceCurve;
    private final AbilityService abilityService;
    private final SkillCache skillCache;
    private final EventBus eventBus;

    // TODO: use doubles for Experience instead of integer.
    @Override
    public void addExperience(UUID player, int amount, SkillType skillType, XpSource source) {

        int finalAmount = getFinalAmount(player, amount, skillType);

        Skill skill = getOrCreateSkill(player, skillType);

        LevelUpResult result = skill.addExperience(finalAmount, experienceCurve);
        playerDataCache.markDirty(player);

        eventBus.post(
                new ExperienceGainEvent(player, finalAmount , skillType, source, result)
        );

        if (result.leveledUp()) {
            handleLevelUp(player, skillType, result);
        }
    }

    private void handleLevelUp(UUID player, SkillType skillType, LevelUpResult result) {
        int oldLevel = result.newLevel() - result.levelsGained();
        int newLevel = result.newLevel();

        eventBus.post(
                new LevelUpEvent(
                        player,
                        skillType,
                        oldLevel,
                        newLevel
                )
        );

        postAbilityUpgrades(
                player,
                skillType,
                oldLevel,
                newLevel
        );
    }

    private void postAbilityUpgrades(UUID player, SkillType skillType, int oldLevel, int newLevel) {
        for (AbilityType abilityType : abilityRegistry.abilityTypesFor(skillType)) {
            abilityService
                    .getUpgrade(skillType, abilityType, oldLevel, newLevel)
                    .ifPresent(upgrade ->
                            eventBus.post(
                                    new AbilityUpgradeEvent(
                                            player, upgrade.abilityType(), upgrade.before(), upgrade.after()
                                    )
                            )
                    );
        }
    }

    private Skill getOrCreateSkill(UUID player, SkillType skillType) {
        return skillCache.getSkill(player, skillType)
                .orElseGet(() -> {
                    // if skill doesn't exist yet, create it and save it to cache
                    Skill newSkill = new Skill(skillType);
                    skillCache.saveSkill(player, newSkill);
                    return newSkill;
                });
    }

    private int getFinalAmount(UUID player, int amount, SkillType skillType) {
        double multiplier = Math.max(
                1.0,
                abilityService.getXpMultiplier(
                        skillType,
                        getLevel(player, skillType)
                )
        );

        return (int) Math.round(amount * multiplier);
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