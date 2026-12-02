package io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Serializes per-player mutations and publishes immutable status maps to readers. */
@Component
@RequiredArgsConstructor
public class EncounterCacheImpl implements EncounterCache {
    private final ConcurrentMap<UUID, Map<String, EncounterStatus>> cache =
            new ConcurrentHashMap<>();
    private final PlayerDataCache playerDataCache;

    @Override
    public void put(UUID player, String encounterId, EncounterStatus status) {
        Objects.requireNonNull(player, "player");
        requireEncounterId(encounterId);
        Objects.requireNonNull(status, "status");
        boolean[] changed = {false};
        cache.compute(player, (ignored, existing) -> {
            if (existing != null && existing.get(encounterId) == status) {
                return existing;
            }
            Map<String, EncounterStatus> updated = new HashMap<>(
                    existing == null ? Map.of() : existing);
            updated.put(encounterId, status);
            changed[0] = true;
            return Map.copyOf(updated);
        });
        if (changed[0]) {
            markDirty(player);
        }
    }

    @Override
    public boolean compareAndSet(
            UUID player,
            String encounterId,
            EncounterStatus expected,
            EncounterStatus status
    ) {
        Objects.requireNonNull(player, "player");
        requireEncounterId(encounterId);
        Objects.requireNonNull(expected, "expected");
        Objects.requireNonNull(status, "status");
        boolean[] changed = {false};
        cache.computeIfPresent(player, (ignored, existing) -> {
            if (expected == status || existing.get(encounterId) != expected) {
                return existing;
            }
            Map<String, EncounterStatus> updated = new HashMap<>(existing);
            updated.put(encounterId, status);
            changed[0] = true;
            return Map.copyOf(updated);
        });
        if (changed[0]) {
            markDirty(player);
        }
        return changed[0];
    }

    @Override
    public void putAll(UUID player, Map<String, EncounterStatus> statuses) {
        Objects.requireNonNull(player, "player");
        Map<String, EncounterStatus> loaded = Map.copyOf(
                Objects.requireNonNull(statuses, "statuses")
        );

        loaded.keySet().forEach(EncounterCacheImpl::requireEncounterId);
        if (loaded.isEmpty()) {
            return;
        }
        cache.compute(player, (ignored, existing) -> {
            Map<String, EncounterStatus> merged = new HashMap<>(
                    existing == null ? Map.of() : existing);
            loaded.forEach(merged::putIfAbsent);
            return Map.copyOf(merged);
        });
    }

    @Override
    public Optional<EncounterStatus> get(UUID player, String encounterId) {
        Objects.requireNonNull(player, "player");
        requireEncounterId(encounterId);
        return Optional.ofNullable(getAll(player).get(encounterId));
    }

    @Override
    public Map<String, EncounterStatus> getAll(UUID player) {
        return cache.getOrDefault(Objects.requireNonNull(player, "player"), Map.of());
    }

    @Override
    public Map<String, EncounterStatus> remove(UUID player) {
        Map<String, EncounterStatus> removed = cache.remove(
                Objects.requireNonNull(player, "player"));
        return removed == null ? Map.of() : removed;
    }

    @Override
    public Map<UUID, Map<String, EncounterStatus>> getAllCached() {
        return Map.copyOf(cache);
    }

    @Override
    public void markDirty(UUID player) {
        playerDataCache.markDirty(Objects.requireNonNull(player, "player"));
    }

    /** Rejects invalid keys before computing any player mutation. */
    private static void requireEncounterId(String encounterId) {
        Objects.requireNonNull(encounterId, "encounterId");
        if (encounterId.isBlank()) {
            throw new IllegalArgumentException("Encounter definition key must not be blank");
        }
    }
}
