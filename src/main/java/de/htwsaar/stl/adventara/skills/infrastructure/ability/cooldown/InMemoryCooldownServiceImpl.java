package de.htwsaar.stl.adventara.skills.infrastructure.ability.cooldown;

import de.htwsaar.stl.adventara.skills.domain.ability.cooldown.CooldownService;

import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.skills.infrastructure.ability.InMemoryActiveEffectServiceImpl;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class InMemoryCooldownServiceImpl implements CooldownService {

    private record CooldownEntry(Instant activatedAt, Duration duration) {}

    private final Clock clock;
    private final Map<UUID, Map<AbilityType, CooldownEntry>> activeCooldowns = new ConcurrentHashMap<>();

    public InMemoryCooldownServiceImpl(Clock clock) {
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

        return entries.stream()
                .max(Comparator.comparing(CooldownEntry::duration))
                .map(CooldownEntry::duration)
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

    // TODO: periodic cleanup of Cooldowns, so it doesnt grow infinitely
}
