package de.htwsaar.stl.adventara.encounters.application.port.inbound;

import de.htwsaar.stl.adventara.encounters.domain.model.session.EncounterSession;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Read-only snapshots of running encounter sessions. */
public interface EncounterSessionQuery {
    List<EncounterSession> findSessionsForPlayer(UUID playerId);

    Optional<EncounterSession> findSession(String encounterId);

    Optional<EncounterSession> findSessionByEntity(UUID entityId);
}
