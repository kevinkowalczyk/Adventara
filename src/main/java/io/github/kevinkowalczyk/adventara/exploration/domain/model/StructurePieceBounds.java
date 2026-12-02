package io.github.kevinkowalczyk.adventara.exploration.domain.model;

/**
 * Bukkit-independent axis-aligned bounds of one generated structure piece.
 * Minimum borders are inclusive and maximum borders are exclusive, matching
 * Bukkit's bounding-box containment semantics.
 */
public record StructurePieceBounds(
        double minX,
        double minY,
        double minZ,
        double maxX,
        double maxY,
        double maxZ
) {

    public StructurePieceBounds {
        if (minX > maxX || minY > maxY || minZ > maxZ) {
            throw new IllegalArgumentException("Minimum bounds must not exceed maximum bounds");
        }
    }

    /** Returns whether the position lies inside this structure piece. */
    public boolean contains(double x, double y, double z) {
        return x >= minX && x < maxX
                && y >= minY && y < maxY
                && z >= minZ && z < maxZ;
    }
}
