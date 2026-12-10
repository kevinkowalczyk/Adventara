package io.github.kevinkowalczyk.adventara.encounters.application.port.outbound;

import io.github.kevinkowalczyk.adventara.encounters.application.model.EncounterStartResult;
import java.util.UUID;

/** Reports encounter start outcomes without exposing a player or platform API to coordination code. */
public interface EncounterStartFeedback {
    /**
     * Accepts feedback from any thread; the adapter owns player-context dispatch.
     * Acceptance does not acknowledge actual delivery.
     * Offline players may be ignored.
     *
     * @param playerId the player who explicitly requested the encounter
     * @param result the start outcome, including failed starts whose cleanup could not complete
     */
    void send(UUID playerId, EncounterStartResult result);
}
