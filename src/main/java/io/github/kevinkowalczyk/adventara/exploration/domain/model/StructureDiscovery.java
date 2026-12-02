package io.github.kevinkowalczyk.adventara.exploration.domain.model;

/**
 * Persistent identity of a structure discovered by a player. The containing
 * cache supplies the player and world dimensions of that identity.
 */
public record StructureDiscovery(
        StructureType type,
        long structureKey
) {
}
