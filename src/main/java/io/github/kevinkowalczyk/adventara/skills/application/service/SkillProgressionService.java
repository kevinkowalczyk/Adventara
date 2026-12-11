package io.github.kevinkowalczyk.adventara.skills.application.service;

import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import io.github.kevinkowalczyk.adventara.skills.application.port.outbound.SkillStore;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillAdministration;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillExperienceRecorder;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.AbilityUpgradePolicy;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.definition.AbilityDefinition;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.definition.AbilityDefinitionIndex;
import io.github.kevinkowalczyk.adventara.skills.domain.events.AbilityUpgradeEvent;
import io.github.kevinkowalczyk.adventara.skills.domain.events.ExperienceGainEvent;
import io.github.kevinkowalczyk.adventara.skills.domain.events.LevelUpEvent;
import io.github.kevinkowalczyk.adventara.skills.domain.experience.Experience;
import io.github.kevinkowalczyk.adventara.skills.domain.model.LevelUpResult;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.domain.model.XpSource;
import io.github.kevinkowalczyk.adventara.skills.domain.progression.experience.ExperienceCurve;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Applies experience awards and administrative level changes to the cached skills.
 *
 * <p>A skill that is not cached counts as level one when the XP multiplier is selected.
 */
@Service
public class SkillProgressionService implements SkillExperienceRecorder, SkillAdministration {
    private static final int INITIAL_LEVEL = 1;

    private final SkillStore skills;
    private final ExperienceCurve experienceCurve;
    private final AbilityDefinitionIndex definitions;
    private final AbilityUpgradePolicy upgradePolicy;
    private final DomainEventPublisher events;

    public SkillProgressionService(
            SkillStore skills,
            ExperienceCurve experienceCurve,
            List<AbilityDefinition> definitions,
            DomainEventPublisher events
    ) {
        this.skills = skills;
        this.experienceCurve = experienceCurve;
        this.definitions = new AbilityDefinitionIndex(definitions);
        this.upgradePolicy = new AbilityUpgradePolicy(this.definitions);
        this.events = events;
    }

    @Override
    public void addExperience(UUID player, long amount, SkillType skillType, XpSource source) {
        long finalAmount = scaledAmount(player, amount, skillType);
        Skill skill = skills.getOrCreate(player, skillType);
        LevelUpResult result = skill.addExperience(finalAmount, experienceCurve);
        skills.markDirty(player);

        events.publish(new ExperienceGainEvent(player, finalAmount, skillType, source, result));
        if (result.leveledUp()) {
            int newLevel = result.newLevel();
            int oldLevel = newLevel - result.levelsGained();
            events.publish(new LevelUpEvent(player, skillType, oldLevel, newLevel));
            upgradePolicy.upgrades(skillType, oldLevel, newLevel).forEach(upgrade ->
                    events.publish(new AbilityUpgradeEvent(
                            player, upgrade.abilityType(), upgrade.before(), upgrade.after())));
        }
    }

    @Override
    public void setLevel(UUID player, SkillType skillType, int level) {
        Skill skill = skills.getOrCreate(player, skillType);
        int currentLevel = skill.getAbilityLevel();
        skill.setLevel(level);
        skills.markDirty(player);
        if (currentLevel < level) {
            events.publish(new LevelUpEvent(player, skillType, currentLevel, level));
        }
    }

    private long scaledAmount(UUID player, long amount, SkillType skillType) {
        int level = skills.getSkill(player, skillType)
                .map(Skill::getAbilityLevel)
                .orElse(INITIAL_LEVEL);
        return Experience.multiply(Experience.fromWholeXp(amount),
                definitions.xpMultiplier(skillType, level));
    }
}
