package io.github.kevinkowalczyk.adventara.playerdata.application.service;

import io.github.kevinkowalczyk.adventara.playerdata.application.port.inbound.PlayerDataReadinessQuery;
import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadiness;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Provides read-only access to the current player-data generation's readiness. */
@Service
public class PlayerDataReadinessQueryService implements PlayerDataReadinessQuery {

    private final PlayerLoadCoordinator loadCoordinator;

    /**
     * Creates the query service from the existing player-load generation coordinator.
     *
     * @param loadCoordinator source of active generation and readiness state
     */
    public PlayerDataReadinessQueryService(PlayerLoadCoordinator loadCoordinator) {
        this.loadCoordinator = Objects.requireNonNull(loadCoordinator);
    }

    @Override
    public PlayerDataReadiness getReadiness(UUID playerId) {
        return loadCoordinator.getReadiness(playerId);
    }
}
