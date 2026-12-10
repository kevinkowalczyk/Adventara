package io.github.kevinkowalczyk.adventara.skills.infrastructure.ability;

import io.github.kevinkowalczyk.adventara.skills.application.port.outbound.ActiveAbilityEffectStore;

import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class InMemoryActiveAbilityEffectStore implements ActiveAbilityEffectStore {

    private record ActiveEntry(Instant activatedAt, Duration duration) {
        boolean isExpired(Clock clock) {
            return Duration.between(activatedAt, clock.instant()).compareTo(duration) >= 0;
        }
    }

    private final Clock clock;
    private final Map<UUID, Map<AbilityType, ActiveEntry>> activeEffects = new ConcurrentHashMap<>();

    public InMemoryActiveAbilityEffectStore(Clock clock) {
        this.clock = clock;
    }

    @Override
    public boolean isActive(UUID player, AbilityType abilityType) {
        ActiveEntry entry = activeEffects.getOrDefault(player, Map.of()).get(abilityType);
        return entry != null && !entry.isExpired(clock);
    }

    @Override
    public void activate(UUID player, AbilityType abilityType, Duration duration) {
        activeEffects.computeIfAbsent(player, k -> new ConcurrentHashMap<>())
                .put(abilityType, new ActiveEntry(clock.instant(), duration));
    }

    @Override
    public Duration longestDuration(UUID player) {
        Collection<ActiveEntry> entries = activeEffects.getOrDefault(player, Map.of()).values();
        Instant now = clock.instant();
        return entries.stream()
                .map(entry -> entry.duration().minus(Duration.between(entry.activatedAt(), now)))
                .map(remaining -> remaining.isNegative() ? Duration.ZERO : remaining)
                .max(Comparator.naturalOrder())
                .orElse(Duration.ZERO);
    }

    @Override
    public void remove(UUID player) {
        activeEffects.remove(player);
    }
}
