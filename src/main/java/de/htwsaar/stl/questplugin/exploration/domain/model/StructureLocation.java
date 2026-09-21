package de.htwsaar.stl.questplugin.exploration.domain.model;

/**
 * Identifies one generated structure inside a world.
 *
 * @param type supported quest-facing structure type
 * @param structureKey compact key derived from the minimum X/Z coordinates of
 *                     the structure's complete bounding box
 */
public record StructureLocation(StructureType type, long structureKey) {
}
