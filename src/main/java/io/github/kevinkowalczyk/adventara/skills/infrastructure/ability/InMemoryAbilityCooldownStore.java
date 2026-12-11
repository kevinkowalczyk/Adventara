package io.github.kevinkowalczyk.adventara.skills.infrastructure.ability;

import io.github.kevinkowalczyk.adventara.skills.application.port.outbound.AbilityCooldownStore;

import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class InMemoryAbilityCooldownStore implements AbilityCooldownStore {

    private record CooldownEntry(Instant activatedAt, Duration duration) {}

    private final Clock clock;
    private final Map<UUID, Map<AbilityType, CooldownEntry>> activeCooldowns = new ConcurrentHashMap<>();

    public InMemoryAbilityCooldownStore(Clock clock) {
        this.clock = clock;
    }

    @Override
    public boolean isAvailable(UUID player, AbilityType abilityType) {
        return getRemaining(player, abilityType).isZero();
    }

    @Override
    public Duration getRemaining(UUID player, AbilityType abilityType) {
        CooldownEntry entry = activeCooldowns.getOrDefault(player, Map.of()).get(abilityType);

        if (entry == null) {
            return Duration.ZERO;
        }

        Duration elapsed = Duration.between(entry.activatedAt(), clock.instant());
        Duration left = entry.duration().minus(elapsed);

        return left.isNegative() ? Duration.ZERO : left;
    }

    @Override
    public Duration longestDuration(UUID player) {
        Collection<CooldownEntry> entries = activeCooldowns.getOrDefault(player, Map.of()).values();
        Instant now = clock.instant();
        return entries.stream()
                .map(entry -> entry.duration().minus(Duration.between(entry.activatedAt(), now)))
                .map(remaining -> remaining.isNegative() ? Duration.ZERO : remaining)
                .max(Comparator.naturalOrder())
                .orElse(Duration.ZERO);
    }

    @Override
    public void trigger(UUID player, AbilityType abilityType, Duration duration) {
        activeCooldowns.computeIfAbsent(player, k -> new ConcurrentHashMap<>())
                .put(abilityType, new CooldownEntry(clock.instant(), duration));
    }

    @Override
    public void remove(UUID player) {
        activeCooldowns.remove(player);
    }

}
