package de.htwsaar.stl.adventara.encounters.domain.service;

import de.htwsaar.stl.adventara.encounters.domain.model.EncounterStatus;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Queries cached encounter outcomes and commits conditional updates independently of Minecraft. */
public interface EncounterStatusService {
    /**
     * Reads a cached outcome without creating defaults or performing database work.
     *
     * @param player the nonnull player UUID
     * @param encounterId the nonblank definition key
     * @return the outcome, or empty when the player or definition is not cached
     */
    Optional<EncounterStatus> getEncounterStatus(UUID player, String encounterId);

    /**
     * Captures all cached outcomes for a player.
     *
     * @param player the nonnull player UUID
     * @return an immutable snapshot, or an empty map when the player is absent
     */
    Map<String, EncounterStatus> getAllFor(UUID player);

    /**
     * Finds cached definition keys matching an outcome without modifying player data.
     *
     * @param player the nonnull player UUID
     * @param status the nonnull outcome to match
     * @return an immutable set of matching encounter keys
     */
    Set<String> getEncountersWithStatus(UUID player, EncounterStatus status);

    /**
     * Atomically replaces a cached outcome matching the expected value and publishes an event.
     * Transition rules belong to the lifecycle service. Missing entries are never created,
     * and a competing update returns false without retrying.
     *
     * @param player the nonnull player UUID
     * @param encounterId the nonblank definition key
     * @param expected the nonnull outcome that must still be cached
     * @param status the nonnull requested outcome
     * @return true if changed; false if missing, unchanged or no longer matching expected
     */
    boolean compareAndSetStatus(UUID player, String encounterId,
                                EncounterStatus expected, EncounterStatus status);
}
