package de.htwsaar.stl.adventara.encounters.application.service;

import de.htwsaar.stl.adventara.encounters.application.port.inbound.EncounterStatusQuery;
import de.htwsaar.stl.adventara.encounters.domain.model.EncounterStatus;
import de.htwsaar.stl.adventara.encounters.domain.service.EncounterStatusService;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Serves encounter statuses from the existing status service. */
@Service
@RequiredArgsConstructor
public class EncounterStatusQueryService implements EncounterStatusQuery {
    private final EncounterStatusService statuses;

    @Override
    public Map<String, EncounterStatus> allFor(UUID player) {
        return statuses.getAllFor(player);
    }
}
