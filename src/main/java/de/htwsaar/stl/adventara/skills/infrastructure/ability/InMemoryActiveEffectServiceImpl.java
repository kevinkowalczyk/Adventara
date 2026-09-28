package de.htwsaar.stl.adventara.skills.infrastructure.ability;

import de.htwsaar.stl.adventara.skills.domain.ability.ActiveEffectService;

import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class InMemoryActiveEffectServiceImpl implements ActiveEffectService {

    private record ActiveEntry(Instant activatedAt, Duration duration) {
        boolean isExpired() {
            return Duration.between(activatedAt, Instant.now()).compareTo(duration) >= 0;
        }
    }

    private final Map<UUID, Map<AbilityType, ActiveEntry>> activeEffects = new ConcurrentHashMap<>();

    @Override
    public boolean isActive(UUID player, AbilityType abilityType) {
        ActiveEntry entry = activeEffects.getOrDefault(player, Map.of()).get(abilityType);
        return entry != null && !entry.isExpired();
    }

    @Override
    public void activate(UUID player, AbilityType abilityType, Duration duration) {
        activeEffects.computeIfAbsent(player, k -> new ConcurrentHashMap<>())
                .put(abilityType, new ActiveEntry(Instant.now(), duration));
    }
}