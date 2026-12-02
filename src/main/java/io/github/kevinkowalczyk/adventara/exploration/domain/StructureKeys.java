package io.github.kevinkowalczyk.adventara.exploration.domain;

/**
 * Encodes the horizontal origin of a generated structure into a compact,
 * reversible database key.
 */
public final class StructureKeys {

    private StructureKeys() {
    }

    public static long of(int originX, int originZ) {
        return ((long) originX << 32) | (originZ & 0xFFFFFFFFL);
    }

    public static int originX(long structureKey) {
        return (int) (structureKey >> 32);
    }

    public static int originZ(long structureKey) {
        return (int) structureKey;
    }
}
