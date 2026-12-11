package io.github.kevinkowalczyk.adventara.skills.application.service;

import io.github.kevinkowalczyk.adventara.skills.application.port.outbound.ActiveAbilityEffectStore;
import io.github.kevinkowalczyk.adventara.skills.application.port.outbound.SkillStore;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.AbilityCatalogQuery;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.AbilityCheckQuery;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.definition.AbilityDefinition;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.definition.AbilityDefinitionIndex;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValue;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValueFormat;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.List;
import java.util.NavigableMap;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.random.RandomGenerator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Serves the ability catalogue and per-player ability checks. A skill that is not cached counts
 * as level one, the same default a new skill starts with.
 */
@Slf4j
@Service
public class AbilityQueryService implements AbilityCatalogQuery, AbilityCheckQuery {
    private static final int INITIAL_LEVEL = 1;

    private final AbilityDefinitionIndex definitions;
    private final SkillStore skills;
    private final ActiveAbilityEffectStore activeEffects;
    private final RandomGenerator random;

    @Autowired
    public AbilityQueryService(
            List<AbilityDefinition> definitions,
            SkillStore skills,
            ActiveAbilityEffectStore activeEffects
    ) {
        this(definitions, skills, activeEffects, new Random());
    }

    AbilityQueryService(
            List<AbilityDefinition> definitions,
            SkillStore skills,
            ActiveAbilityEffectStore activeEffects,
            RandomGenerator random
    ) {
        this.definitions = new AbilityDefinitionIndex(definitions);
        this.skills = skills;
        this.activeEffects = activeEffects;
        this.random = random;
    }

    @Override
    public Set<AbilityType> abilityTypesFor(SkillType skill) {
        return definitions.abilityTypesFor(skill);
    }

    @Override
    public NavigableMap<Integer, AbilityValue> levelsFor(SkillType skill, AbilityType ability) {
        return definitions.levelsFor(skill, ability);
    }

    @Override
    public boolean rollChance(UUID player, SkillType skill, AbilityType ability) {
        if (ability.getValueFormat() != AbilityValueFormat.CHANCE_PERCENT) {
            log.warn("{} is not a percent ability!", ability);
            return false;
        }
        return valueOf(player, skill, ability)
                .map(value -> random.nextDouble() < value.value())
                .orElse(false);
    }

    @Override
    public Optional<AbilityValue> valueOf(UUID player, SkillType skill, AbilityType ability) {
        return definitions.highestApplicableAbility(skill, ability, levelOf(player, skill));
    }

    @Override
    public boolean isActive(UUID player, AbilityType ability) {
        return activeEffects.isActive(player, ability);
    }

    private int levelOf(UUID player, SkillType skill) {
        return skills.getSkill(player, skill).map(Skill::getAbilityLevel).orElse(INITIAL_LEVEL);
    }
}
