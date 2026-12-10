package io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache;

import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterStatusStore;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Thread-safe player outcomes; active encounter sessions are managed separately. */
public interface EncounterCache extends EncounterStatusStore {
    /**
     * Stores a status and marks the player dirty only when the cached value changes.
     *
     * @param player the nonnull player UUID
     * @param encounterId the nonblank encounter definition key
     * @param status the nonnull outcome to store
     */
    void put(UUID player, String encounterId, EncounterStatus status);

    /**
     * Replaces an existing outcome only when it still matches the expected value.
     * Missing or equal values remain unchanged, and only a successful change marks dirty.
     *
     * @param player the nonnull player UUID
     * @param encounterId the nonblank definition key
     * @param expected the nonnull cached outcome required for the change
     * @param status the nonnull replacement outcome
     * @return whether an existing entry was changed
     */
    boolean compareAndSet(
            UUID player,
            String encounterId,
            EncounterStatus expected,
            EncounterStatus status
    );

    /**
     * Adds loaded statuses without replacing existing values or marking the player dirty.
     * Invalid input is rejected before any mutation; an empty map creates no cache entry.
     *
     * @param player the nonnull player UUID
     * @param statuses loaded outcomes with nonblank keys and nonnull values
     */
    void putAll(UUID player, Map<String, EncounterStatus> statuses);

    /**
     * Reads an outcome without inventing a default for missing cache data.
     *
     * @param player the nonnull player UUID
     * @param encounterId the nonblank encounter definition key
     * @return the cached outcome, or empty when the player or encounter is absent
     */
    Optional<EncounterStatus> get(UUID player, String encounterId);

    /**
     * Reads one player's outcomes as an immutable, detached snapshot.
     *
     * @param player the nonnull player UUID
     * @return cached outcomes, or an empty map when the player is absent
     */
    Map<String, EncounterStatus> getAll(UUID player);

    /**
     * Removes the player's outcomes without changing shared player dirty tracking.
     * Saving and player lifecycle coordination remain the caller's responsibility.
     *
     * @param player the nonnull player UUID
     * @return an immutable snapshot of removed outcomes, or an empty map if absent
     */
    Map<String, EncounterStatus> remove(UUID player);

    /**
     * Captures cached players with immutable outer and inner maps. Each player's values
     * are consistent; concurrent changes across players need not share one instant.
     *
     * @return detached snapshots of all observed player outcomes
     */
    Map<UUID, Map<String, EncounterStatus>> getAllCached();

    /**
     * Marks the player dirty through the existing shared player-data tracking.
     *
     * @param player the nonnull player UUID
     */
    void markDirty(UUID player);
}
