package io.github.kevinkowalczyk.adventara.encounters.application.port.inbound;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.PlayerEncounterStatuses;
import java.util.UUID;

/** Read-only access to a player's encounter statuses for other features. */
public interface EncounterStatusQuery {
    /**
     * @param player player whose statuses are read
     * @return immutable statuses by encounter ID; encounters without a status are absent
     */
    PlayerEncounterStatuses allFor(UUID player);
}
