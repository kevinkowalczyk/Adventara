package de.htwsaar.stl.adventara.encounters.application.port.inbound;

import de.htwsaar.stl.adventara.encounters.domain.model.EncounterStatus;
import java.util.Map;
import java.util.UUID;

/** Read-only access to a player's encounter statuses for other features. */
public interface EncounterStatusQuery {
    /**
     * @param player player whose statuses are read
     * @return statuses by encounter ID; encounters without a status are absent
     */
    Map<String, EncounterStatus> allFor(UUID player);
}
