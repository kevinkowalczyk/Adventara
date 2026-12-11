package io.github.kevinkowalczyk.adventara.encounters.application.port.inbound;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import java.util.UUID;

/** Records how a player's encounter attempt ended. */
public interface EncounterOutcomeRecorder {
    /**
     * Marks the encounter completed when its current status allows that transition.
     *
     * @param player player who completed the encounter
     * @param encounterId configured encounter
     * @return whether the status changed; false for unloaded players, unknown encounters,
     *         disallowed transitions or a concurrent change
     */
    boolean completeEncounter(UUID player, EncounterId encounterId);

    /**
     * Marks the encounter failed when its current status allows that transition.
     *
     * @param player player who failed the encounter
     * @param encounterId configured encounter
     * @return whether the status changed, under the same conditions as completion
     */
    boolean failEncounter(UUID player, EncounterId encounterId);
}
