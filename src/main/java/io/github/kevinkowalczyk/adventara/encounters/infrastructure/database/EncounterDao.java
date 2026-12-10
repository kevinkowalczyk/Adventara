package io.github.kevinkowalczyk.adventara.encounters.infrastructure.database;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.PlayerEncounterStatuses;
import java.util.UUID;

/** Stores each player's persistent encounter outcomes independently of active sessions. */
public interface EncounterDao {
    /**
     * Inserts or updates the supplied statuses in one transaction. Omitted entries retain
     * their status, and unknown definition keys are ignored. An empty effective save does
     * not create a player. Null keys or values are rejected before database writes.
     *
     * @param outcomes the player and the statuses indexed by persisted encounter definition key;
     *                 the player is created if a known status needs saving
     */
    void savePlayer(PlayerEncounterStatuses outcomes);

    /**
     * Reads all persisted definitions with this player's status. Missing statuses, including
     * those of unknown players, default to INCOMPLETE without creating database rows.
     *
     * @param playerId the player whose encounter outcomes are requested
     * @return an immutable snapshot of the player's statuses by definition key
     */
    PlayerEncounterStatuses readPlayerEncounters(UUID playerId);
}
