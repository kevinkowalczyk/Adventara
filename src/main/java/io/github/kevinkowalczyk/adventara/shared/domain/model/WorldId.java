package io.github.kevinkowalczyk.adventara.shared.domain.model;

import java.util.Objects;
import java.util.UUID;

/**
 * Identifies a world. It wraps the Bukkit world UID so a world id cannot be mixed up with a player
 * UUID, which has the same type underneath. Code works with {@code WorldId} only; the raw UUID is
 * converted at the edges (Bukkit worlds, database rows) with {@link #of(UUID)} and back with
 * {@link #value()}.
 *
 * @param value the world UID; never {@code null}
 */
public record WorldId(UUID value) implements Comparable<WorldId> {

    public WorldId {
        Objects.requireNonNull(value, "value");
    }

    public static WorldId of(UUID value) {
        return new WorldId(value);
    }

    @Override
    public int compareTo(WorldId other) {
        return value.compareTo(other.value);
    }

    /** Returns the world UID text, so log messages and formatted text stay unchanged. */
    @Override
    public String toString() {
        return value.toString();
    }
}
