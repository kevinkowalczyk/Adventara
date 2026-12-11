package io.github.kevinkowalczyk.adventara.skills.integration;

import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.AbilityActivationUseCase;
import io.github.kevinkowalczyk.adventara.skills.application.port.outbound.AbilityCooldownStore;
import io.github.kevinkowalczyk.adventara.skills.application.port.outbound.ActiveAbilityEffectStore;
import io.github.kevinkowalczyk.adventara.skills.application.service.AbilityActivationService;
import io.github.kevinkowalczyk.adventara.skills.application.service.SkillProgressionService;
import io.github.kevinkowalczyk.adventara.skills.application.service.SkillQueryService;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.definition.AbilityDefinition;
import io.github.kevinkowalczyk.adventara.skills.domain.progression.experience.ExperienceCurve;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.ability.InMemoryAbilityCooldownStore;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.ability.InMemoryActiveAbilityEffectStore;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.SkillCache;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.definition.AbilityConfigLoader;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.definition.ExperienceCurveConfigLoader;
import io.github.kevinkowalczyk.adventara.testsupport.MutableClock;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingDomainEventPublisher;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.util.List;

/**
 * The skill services wired by hand: the real caches, in-memory ability stores, the abilities and
 * experience curve read from the test resources, and a recording event publisher.
 */
final class SkillsTestFixture {

    final MutableClock clock = new MutableClock(Instant.parse("2026-10-05T12:00:00Z"));
    final SkillCache skillCache = new SkillCache(new PlayerDataCache());
    final ActiveAbilityEffectStore activeEffects = new InMemoryActiveAbilityEffectStore(clock);
    final AbilityCooldownStore cooldowns = new InMemoryAbilityCooldownStore(clock);
    final RecordingDomainEventPublisher events = new RecordingDomainEventPublisher();

    private final List<AbilityDefinition> abilityDefinitions = loadAbilityDefinitions();
    private final ExperienceCurve experienceCurve = loadExperienceCurve();

    final AbilityActivationUseCase abilityActivation = new AbilityActivationService(
            abilityDefinitions, skillCache, cooldowns, activeEffects, events);
    final SkillQueryService skillQueries = new SkillQueryService(skillCache, experienceCurve);
    final SkillProgressionService skillProgression = new SkillProgressionService(
            skillCache, experienceCurve, abilityDefinitions, events);

    private static List<AbilityDefinition> loadAbilityDefinitions() {
        try (InputStream input = SkillsTestFixture.class.getResourceAsStream("/abilities.yml")) {
            if (input == null) {
                throw new IllegalStateException("abilities.yml not found on the test classpath");
            }
            return new AbilityConfigLoader().load(input);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private static ExperienceCurve loadExperienceCurve() {
        try (InputStream input = SkillsTestFixture.class.getResourceAsStream("/xpcurve.yml")) {
            if (input == null) {
                throw new IllegalStateException("xpcurve.yml not found on the test classpath");
            }
            return new ExperienceCurveConfigLoader().load(input);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
