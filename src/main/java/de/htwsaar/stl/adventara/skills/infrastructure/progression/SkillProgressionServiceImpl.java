package de.htwsaar.stl.adventara.skills.infrastructure.progression;

import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import de.htwsaar.stl.adventara.skills.domain.ability.AbilityService;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.skills.domain.events.AbilityUpgradeEvent;
import de.htwsaar.stl.adventara.skills.domain.events.ExperienceGainEvent;
import de.htwsaar.stl.adventara.skills.domain.events.LevelUpEvent;
import de.htwsaar.stl.adventara.skills.domain.experience.Experience;
import de.htwsaar.stl.adventara.skills.domain.model.LevelUpResult;
import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.domain.model.XpSource;
import de.htwsaar.stl.adventara.skills.domain.progression.SkillProgressionService;
import de.htwsaar.stl.adventara.skills.domain.progression.experience.ExperienceCurve;
import de.htwsaar.stl.adventara.skills.infrastructure.ability.AbilityRegistry;
import de.htwsaar.stl.adventara.skills.infrastructure.cache.SkillCache;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SkillProgressionServiceImpl implements SkillProgressionService {

    private final AbilityRegistry abilityRegistry;
    private final ExperienceCurve experienceCurve;
    private final AbilityService abilityService;
    private final SkillCache skillCache;
    private final DomainEventPublisher eventPublisher;

    @Override
    public void addExperience(UUID player, long amount, SkillType skillType, XpSource source) {

        long finalAmount = getFinalAmount(player, amount, skillType);

        Skill skill = getOrCreateSkill(player, skillType);

        LevelUpResult result = skill.addExperience(finalAmount, experienceCurve);

        skillCache.markDirty(player);

        eventPublisher.publish(
                new ExperienceGainEvent(player, finalAmount , skillType, source, result)
        );

        if (result.leveledUp()) {
            handleLevelUp(player, skillType, result);
        }
    }

    private void handleLevelUp(UUID player, SkillType skillType, LevelUpResult result) {
        int oldLevel = result.newLevel() - result.levelsGained();
        int newLevel = result.newLevel();

        eventPublisher.publish(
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
                            eventPublisher.publish(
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

    private long getFinalAmount(UUID player, long amount, SkillType skillType) {
        double multiplier = Math.max(
                1.0,
                abilityService.getXpMultiplier(
                        skillType,
                        getLevel(player, skillType)
                )
        );

        return Experience.multiply(Experience.fromWholeXp(amount), multiplier);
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
