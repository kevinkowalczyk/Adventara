package io.github.kevinkowalczyk.adventara.encounters.application.port.inbound;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterSession;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Read-only snapshots of running encounter sessions. */
public interface EncounterSessionQuery {
    List<EncounterSession> findSessionsForPlayer(UUID playerId);

    Optional<EncounterSession> findSession(EncounterId encounterId);

    Optional<EncounterSession> findSessionByEntity(UUID entityId);
}
