package de.htwsaar.stl.adventara.encounters.domain.service;

import java.util.UUID;

/** Applies encounter result transitions; it does not spawn enemies or manage session cleanup. */
public interface EncounterLifecycleService {
    /**
     * Records success for a cached incomplete or previously failed encounter.
     *
     * @param player the nonnull player UUID
     * @param encounterId the nonblank encounter definition key
     * @return true when changed to COMPLETED; false if absent, already completed
     *         or changed concurrently
     */
    boolean completeEncounter(UUID player, String encounterId);

    /**
     * Records failure for a cached incomplete encounter while preserving completed outcomes.
     *
     * @param player the nonnull player UUID
     * @param encounterId the nonblank encounter definition key
     * @return true when changed to FAILED; false if absent, already failed, completed
     *         or changed concurrently
     */
    boolean failEncounter(UUID player, String encounterId);
}
