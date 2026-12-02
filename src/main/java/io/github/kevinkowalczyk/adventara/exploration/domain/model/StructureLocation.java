package io.github.kevinkowalczyk.adventara.exploration.domain.model;

import java.util.List;

/**
 * Identifies one generated structure inside a world.
 *
 * @param type supported quest-facing structure type
 * @param structureKey compact key derived from the minimum X/Z coordinates of
 *                     the structure's complete bounding box
 * @param pieces immutable bounds of the individual structure pieces used to
 *               determine whether a player is actually inside the structure
 */
public record StructureLocation(
        StructureType type,
        long structureKey,
        List<StructurePieceBounds> pieces
) {

    public StructureLocation {
        pieces = List.copyOf(pieces);
    }

    /** Convenience constructor for callers that only need structure identity. */
    public StructureLocation(StructureType type, long structureKey) {
        this(type, structureKey, List.of());
    }

    /** Returns whether the position is inside at least one structure piece. */
    public boolean contains(double x, double y, double z) {
        for (StructurePieceBounds piece : pieces) {
            if (piece.contains(x, y, z)) {
                return true;
            }
        }
        return false;
    }
}
