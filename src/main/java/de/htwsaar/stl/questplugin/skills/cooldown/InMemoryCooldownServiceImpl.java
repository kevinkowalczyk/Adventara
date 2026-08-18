package de.htwsaar.stl.questplugin.skills.cooldown;

import de.htwsaar.stl.questplugin.skills.model.SkillType;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class InMemoryCooldownServiceImpl implements CooldownService {

    private record CooldownEntry(Instant triggeredAt, Duration duration) {}

    private final Map<UUID, Map<SkillType, CooldownEntry>> activeCooldowns = new ConcurrentHashMap<>();

    @Override
    public boolean isAvailable(UUID player, SkillType skillType) {
        return getRemaining(player, skillType).isZero();
    }

    @Override
    public Duration getRemaining(UUID player, SkillType skillType) {
        CooldownEntry entry = activeCooldowns.getOrDefault(player, Map.of()).get(skillType);
        if (entry == null) {
            return Duration.ZERO;
        }

        Duration elapsed = Duration.between(entry.triggeredAt(), Instant.now());
        Duration left = entry.duration().minus(elapsed);

        return left.isNegative() ? Duration.ZERO : left;
    }

    @Override
    public void trigger(UUID player, SkillType skillType, Duration duration) {
        activeCooldowns.computeIfAbsent(player, k -> new ConcurrentHashMap<>())
                .put(skillType, new CooldownEntry(Instant.now(), duration));
    }
}