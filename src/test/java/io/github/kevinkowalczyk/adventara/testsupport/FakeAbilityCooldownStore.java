package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.skills.application.port.outbound.AbilityCooldownStore;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import java.time.Duration;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Fixed remaining durations, with no timer or platform dependency. */
public final class FakeAbilityCooldownStore implements AbilityCooldownStore {
    private final Map<UUID, Map<AbilityType, Duration>> entries = new HashMap<>();

    @Override
    public boolean isAvailable(UUID player, AbilityType ability) {
        return getRemaining(player, ability).compareTo(Duration.ZERO) <= 0;
    }

    @Override
    public Duration getRemaining(UUID player, AbilityType ability) {
        return entries.getOrDefault(player, Map.of()).getOrDefault(ability, Duration.ZERO);
    }

    @Override
    public Duration longestDuration(UUID player) {
        return entries.getOrDefault(player, Map.of()).values().stream()
                .max(Comparator.naturalOrder()).orElse(Duration.ZERO);
    }

    @Override
    public void trigger(UUID player, AbilityType ability, Duration duration) {
        entries.computeIfAbsent(player, ignored -> new HashMap<>()).put(ability, duration);
    }

    @Override
    public void remove(UUID player) {
        entries.remove(player);
    }
}
