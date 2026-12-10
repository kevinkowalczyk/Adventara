package io.github.kevinkowalczyk.adventara.encounters.application.service;

import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterStatusStore;
import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterStatusQuery;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.PlayerEncounterStatuses;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Serves encounter statuses from the status store. */
@Service
@RequiredArgsConstructor
public class EncounterStatusQueryService implements EncounterStatusQuery {
    private final EncounterStatusStore statuses;

    @Override
    public PlayerEncounterStatuses allFor(UUID player) {
        return statuses.getAll(player);
    }
}
