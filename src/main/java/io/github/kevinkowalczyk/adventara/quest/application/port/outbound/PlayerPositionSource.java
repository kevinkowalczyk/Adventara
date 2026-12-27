package io.github.kevinkowalczyk.adventara.quest.application.port.outbound;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldPosition;
import java.util.Optional;
import java.util.UUID;

/** Queries the current horizontal position of an online player. */
public interface PlayerPositionSource {

    /**
     * @param player player ID to inspect
     * @return current world and horizontal position, or empty if offline or unavailable
     */
    Optional<WorldPosition> currentPosition(UUID player);
}
