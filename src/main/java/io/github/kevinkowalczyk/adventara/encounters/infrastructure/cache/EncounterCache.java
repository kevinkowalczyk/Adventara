package io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache;

import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterStatusStore;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.PlayerEncounterStatuses;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Thread-safe player outcomes; active encounter sessions are managed separately. Serializes
 * per-player mutations and publishes immutable status maps to readers.
 */
@Component
@RequiredArgsConstructor
public final class EncounterCache implements EncounterStatusStore {
    private final ConcurrentMap<UUID, Map<String, EncounterStatus>> cache =
            new ConcurrentHashMap<>();
    private final PlayerDataCache playerDataCache;

    /**
     * Stores a status and marks the player dirty only when the cached value changes.
     *
     * @param player the nonnull player UUID
     * @param encounterId the nonblank encounter definition key
     * @param status the nonnull outcome to store
     */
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

    /**
     * Adds loaded statuses without replacing existing values or marking the player dirty.
     * Invalid input is rejected before any mutation; an empty snapshot creates no cache entry.
     *
     * @param snapshot the loaded outcomes of one player, with nonblank keys and nonnull values
     */
    public void putAll(PlayerEncounterStatuses snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        UUID player = snapshot.player();
        Map<String, EncounterStatus> loaded = snapshot.statuses();

        loaded.keySet().forEach(EncounterCache::requireEncounterId);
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
        return getAll(player).statusOf(encounterId);
    }

    @Override
    public PlayerEncounterStatuses getAll(UUID player) {
        Objects.requireNonNull(player, "player");
        return snapshotOf(player, cache.get(player));
    }

    /**
     * Removes the player's outcomes without changing shared player dirty tracking.
     * Saving and player lifecycle coordination remain the caller's responsibility.
     *
     * @param player the nonnull player UUID
     * @return an immutable snapshot of removed outcomes, or an empty snapshot if absent
     */
    public PlayerEncounterStatuses remove(UUID player) {
        Objects.requireNonNull(player, "player");
        return snapshotOf(player, cache.remove(player));
    }

    /**
     * Captures cached players as immutable snapshots. Each player's values are consistent;
     * concurrent changes across players need not share one instant.
     *
     * @return detached snapshots of all observed player outcomes
     */
    public List<PlayerEncounterStatuses> getAllCached() {
        return List.copyOf(cache.entrySet().stream()
                .map(entry -> snapshotOf(entry.getKey(), entry.getValue()))
                .toList());
    }

    private static PlayerEncounterStatuses snapshotOf(UUID player, Map<String, EncounterStatus> statuses) {
        return statuses == null
                ? PlayerEncounterStatuses.empty(player)
                : new PlayerEncounterStatuses(player, statuses);
    }

    /**
     * Marks the player dirty through the existing shared player-data tracking.
     *
     * @param player the nonnull player UUID
     */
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
