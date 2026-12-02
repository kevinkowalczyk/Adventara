package io.github.kevinkowalczyk.adventara.encounters.domain.model;

/** Horizontal spawn center; terrain height is resolved by a future platform adapter. */
public record EncounterCenter(double x, double z) {
    public EncounterCenter {
        if (!Double.isFinite(x) || !Double.isFinite(z)) {
            throw new IllegalArgumentException("Spawn center coordinates must be finite");
        }
    }
}
