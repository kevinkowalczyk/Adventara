package io.github.kevinkowalczyk.adventara.encounters.infrastructure.database;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import java.util.Map;
import java.util.UUID;

/** Stores each player's persistent encounter outcomes independently of active sessions. */
public interface EncounterDao {
    /**
     * Inserts or updates the supplied statuses in one transaction. Omitted entries retain
     * their status, and unknown definition keys are ignored. An empty effective save does
     * not create a player. Null keys or values are rejected before database writes.
     *
     * @param playerId the player's UUID; created if a known status needs saving
     * @param statuses statuses indexed by persisted encounter definition key
     */
    void savePlayer(UUID playerId, Map<String, EncounterStatus> statuses);

    /**
     * Reads all persisted definitions with this player's status. Missing statuses, including
     * those of unknown players, default to INCOMPLETE without creating database rows.
     *
     * @param playerId the player whose encounter outcomes are requested
     * @return an immutable map of definition keys to statuses
     */
    Map<String, EncounterStatus> readPlayerEncounters(UUID playerId);
}
