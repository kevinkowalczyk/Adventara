package io.github.kevinkowalczyk.adventara.skills.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import io.github.kevinkowalczyk.adventara.skills.application.model.ActivationOutcome;
import io.github.kevinkowalczyk.adventara.skills.application.model.ActivationResult;
import io.github.kevinkowalczyk.adventara.skills.application.port.outbound.AbilityCooldownStore;
import io.github.kevinkowalczyk.adventara.skills.application.port.outbound.ActiveAbilityEffectStore;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.definition.AbilityDefinition;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValue;
import io.github.kevinkowalczyk.adventara.skills.domain.events.AbilityActivatedEvent;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.testsupport.InMemorySkillStore;
import io.github.kevinkowalczyk.adventara.testsupport.MutableClock;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingDomainEventPublisher;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.ability.InMemoryAbilityCooldownStore;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.ability.InMemoryActiveAbilityEffectStore;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.TreeMap;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AbilityActivationServiceTest {
    private final UUID player = UUID.randomUUID();
    private final MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
    private final InMemorySkillStore skills = new InMemorySkillStore();
    private final InMemoryAbilityCooldownStore cooldowns = new InMemoryAbilityCooldownStore(clock);
    private final InMemoryActiveAbilityEffectStore effects = new InMemoryActiveAbilityEffectStore(clock);
    private final RecordingDomainEventPublisher events = new RecordingDomainEventPublisher();

    private AbilityActivationService service(AbilityCooldownStore cooldownStore, ActiveAbilityEffectStore effectStore) {
        return new AbilityActivationService(List.of(
                definition(SkillType.MINING, AbilityType.SUPER_BREAKER, 10, 30.0, 20, 20.0),
                definition(SkillType.WOODCUTTING, AbilityType.TREE_FELLER, 5, 60.0)),
                skills, cooldownStore, effectStore, events);
    }

    private AbilityActivationService service() {
        return service(cooldowns, effects);
    }

    private static AbilityDefinition definition(SkillType skill, AbilityType type, Object... pairs) {
        var levels = new TreeMap<Integer, AbilityValue>();
        for (int index = 0; index < pairs.length; index += 2) {
            levels.put((Integer) pairs[index], new AbilityValue(((Number) pairs[index + 1]).doubleValue()));
        }
        return new AbilityDefinition(skill, type, levels);
    }

    @Test
    void activate_ShouldRejectNonActivatableAbilitiesWithoutSideEffects() {
        ActivationOutcome outcome = service().activate(player, AbilityType.ATTACK_DAMAGE);

        assertThat(outcome.result()).isEqualTo(ActivationResult.ABILITY_NOT_FOUND);
        assertThat(events.events()).isEmpty();
        assertThat(cooldowns.isAvailable(player, AbilityType.ATTACK_DAMAGE)).isTrue();
    }

    @Test
    void activate_ShouldReportLockedBeforeLookingAtCooldowns() {
        skills.put(player, new Skill(9, 0, SkillType.MINING));
        cooldowns.trigger(player, AbilityType.SUPER_BREAKER, Duration.ofSeconds(100));

        ActivationOutcome outcome = service().activate(player, AbilityType.SUPER_BREAKER);

        assertThat(outcome.result()).isEqualTo(ActivationResult.LOCKED);
        assertThat(outcome.remainingCooldown()).isZero();
        assertThat(effects.isActive(player, AbilityType.SUPER_BREAKER)).isFalse();
        assertThat(events.events()).isEmpty();
    }

    @Test
    void activate_ShouldTreatAnUncachedSkillAsLevelOneAndStayLocked() {
        assertThat(service().activate(player, AbilityType.TREE_FELLER).result())
                .isEqualTo(ActivationResult.LOCKED);
    }

    @Test
    void activate_ShouldReportTheRemainingCooldownWhenOnCooldown() {
        skills.put(player, new Skill(10, 0, SkillType.MINING));
        var service = service();
        service.activate(player, AbilityType.SUPER_BREAKER);
        clock.advance(Duration.ofSeconds(12));
        events.clear();

        ActivationOutcome outcome = service.activate(player, AbilityType.SUPER_BREAKER);

        assertThat(outcome.result()).isEqualTo(ActivationResult.ON_COOLDOWN);
        assertThat(outcome.remainingCooldown()).isEqualTo(Duration.ofSeconds(18));
        assertThat(events.events()).isEmpty();
    }

    @Test
    void activate_ShouldStartTheEffectAndTheConfiguredCooldownAndPublishTheEvent() {
        skills.put(player, new Skill(20, 0, SkillType.MINING));

        ActivationOutcome outcome = service().activate(player, AbilityType.SUPER_BREAKER);

        assertThat(outcome.result()).isEqualTo(ActivationResult.ACTIVATED);
        assertThat(effects.isActive(player, AbilityType.SUPER_BREAKER)).isTrue();
        assertThat(cooldowns.getRemaining(player, AbilityType.SUPER_BREAKER))
                .as("the value at level 20 is a 20 second cooldown")
                .isEqualTo(Duration.ofSeconds(20));
        assertThat(events.eventsOf(AbilityActivatedEvent.class)).singleElement().satisfies(event -> {
            assertThat(event.getPlayerId()).isEqualTo(player);
            assertThat(event.getAbilityType()).isEqualTo(AbilityType.SUPER_BREAKER);
            assertThat(event.getDuration()).isEqualTo(Duration.ofSeconds(15));
        });
    }

    @Test
    void activatableAbilities_ShouldListTheTriggerableAbilities() {
        assertThat(service().activatableAbilities())
                .containsExactlyInAnyOrder(AbilityType.TREE_FELLER, AbilityType.SUPER_BREAKER);
    }

    @Test
    void longestRemaining_ShouldUseTheLaterOfCooldownAndEffect() {
        cooldowns.trigger(player, AbilityType.SUPER_BREAKER, Duration.ofSeconds(10));
        effects.activate(player, AbilityType.TREE_FELLER, Duration.ofSeconds(25));

        assertThat(service().longestRemaining(player)).isEqualTo(Duration.ofSeconds(25));
        assertThat(service().longestRemaining(UUID.randomUUID())).isZero();
    }

    @Test
    void forget_ShouldRemoveEffectsEvenWhenCooldownRemovalFails() {
        AbilityCooldownStore failingCooldowns = mock(AbilityCooldownStore.class);
        doThrow(new IllegalStateException("boom")).when(failingCooldowns).remove(player);
        ActiveAbilityEffectStore effectStore = mock(ActiveAbilityEffectStore.class);

        service(failingCooldowns, effectStore).forget(player);

        verify(effectStore).remove(player);
    }
}
