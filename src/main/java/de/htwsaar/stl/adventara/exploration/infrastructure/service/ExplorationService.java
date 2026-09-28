package de.htwsaar.stl.adventara.exploration.infrastructure.service;

import de.htwsaar.stl.adventara.exploration.domain.model.StructureLocation;

import java.util.UUID;

/**
 * Records structure discoveries and publishes their domain event exactly once
 * per player, world, structure type and structure key.
 */
public interface ExplorationService {

    /**
     * Records a structure discovery for a player.
     *
     * @return {@code true} when this was a new discovery, or {@code false}
     *         when it had already been recorded
     */
    boolean discover(UUID player, UUID worldId, StructureLocation structure);

}
