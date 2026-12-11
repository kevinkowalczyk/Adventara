package io.github.kevinkowalczyk.adventara.encounters.application.port.outbound;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.PlayerEncounterStatuses;
import java.util.Optional;
import java.util.UUID;

/**
 * Holds the encounter statuses of loaded players. Calls are synchronous, in-memory and safe from
 * any thread; the store publishes no events.
 */
public interface EncounterStatusStore {
    /**
     * @param player owner of the status
     * @param encounterId configured encounter
     * @return the cached status, or empty when the player is not loaded or the encounter unknown
     */
    Optional<EncounterStatus> get(UUID player, EncounterId encounterId);

    /**
     * @param player owner of the statuses
     * @return immutable snapshot of all cached statuses of the player, empty when not loaded
     */
    PlayerEncounterStatuses getAll(UUID player);

    /**
     * Replaces the status only when it still equals the expected one, marking the player dirty on
     * success.
     *
     * @return whether the status was replaced; false for unloaded players or a different status
     */
    boolean compareAndSet(UUID player, EncounterId encounterId,
                          EncounterStatus expected, EncounterStatus status);
}
