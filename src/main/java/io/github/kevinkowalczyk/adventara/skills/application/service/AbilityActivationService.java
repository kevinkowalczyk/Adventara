package io.github.kevinkowalczyk.adventara.skills.application.service;

import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import io.github.kevinkowalczyk.adventara.skills.application.model.ActivationOutcome;
import io.github.kevinkowalczyk.adventara.skills.application.model.ActivationResult;
import io.github.kevinkowalczyk.adventara.skills.application.port.outbound.AbilityCooldownStore;
import io.github.kevinkowalczyk.adventara.skills.application.port.outbound.ActiveAbilityEffectStore;
import io.github.kevinkowalczyk.adventara.skills.application.port.outbound.SkillStore;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.AbilityActivationUseCase;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.AbilityStateRetention;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.ActivatableAbility;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.definition.AbilityDefinition;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.definition.AbilityDefinitionIndex;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.events.AbilityActivatedEvent;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import java.time.Duration;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Activates on-demand abilities and manages the lifetime of their transient state. A skill that
 * is not cached counts as level one.
 */
@Slf4j
@Service
public class AbilityActivationService implements AbilityActivationUseCase, AbilityStateRetention {
    private static final int INITIAL_LEVEL = 1;

    private final AbilityDefinitionIndex definitions;
    private final SkillStore skills;
    private final AbilityCooldownStore cooldowns;
    private final ActiveAbilityEffectStore activeEffects;
    private final DomainEventPublisher events;
    private final Map<AbilityType, ActivatableAbility> abilities = new EnumMap<>(AbilityType.class);

    public AbilityActivationService(
            List<AbilityDefinition> definitions,
            SkillStore skills,
            AbilityCooldownStore cooldowns,
            ActiveAbilityEffectStore activeEffects,
            DomainEventPublisher events
    ) {
        this.definitions = new AbilityDefinitionIndex(definitions);
        this.skills = skills;
        this.cooldowns = cooldowns;
        this.activeEffects = activeEffects;
        this.events = events;
        ActivatableAbility.ALL.forEach(ability -> abilities.put(ability.ability(), ability));
    }

    @Override
    public ActivationOutcome activate(UUID player, AbilityType abilityType) {
        ActivatableAbility ability = abilities.get(abilityType);
        if (ability == null) {
            return ActivationOutcome.of(ActivationResult.ABILITY_NOT_FOUND);
        }
        int level = skills.getSkill(player, ability.skill())
                .map(Skill::getAbilityLevel)
                .orElse(INITIAL_LEVEL);
        if (!ability.isUnlocked(definitions, level)) {
            return ActivationOutcome.of(ActivationResult.LOCKED);
        }
        if (!cooldowns.isAvailable(player, abilityType)) {
            return new ActivationOutcome(
                    ActivationResult.ON_COOLDOWN, cooldowns.getRemaining(player, abilityType));
        }
        activeEffects.activate(player, abilityType, ability.activeDuration());
        cooldowns.trigger(player, abilityType, ability.cooldownAt(definitions, level));
        events.publish(new AbilityActivatedEvent(player, abilityType, ability.activeDuration()));
        return ActivationOutcome.of(ActivationResult.ACTIVATED);
    }

    @Override
    public Set<AbilityType> activatableAbilities() {
        return Set.copyOf(abilities.keySet());
    }

    @Override
    public Duration longestRemaining(UUID player) {
        Duration cooldown = cooldowns.longestDuration(player);
        Duration effect = activeEffects.longestDuration(player);
        Duration longest = cooldown.compareTo(effect) >= 0 ? cooldown : effect;
        return longest.isNegative() ? Duration.ZERO : longest;
    }

    @Override
    public void forget(UUID player) {
        try {
            cooldowns.remove(player);
        } catch (Exception exception) {
            log.error("Could not remove cooldowns for {}", player, exception);
        }
        try {
            activeEffects.remove(player);
        } catch (Exception exception) {
            log.error("Could not remove active effects for {}", player, exception);
        }
    }
}
