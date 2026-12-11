package io.github.kevinkowalczyk.adventara.encounters.domain.model;

import java.util.Objects;

/**
 * Identifies an encounter definition, e.g. {@code rescue}. It is the {@code id} in encounter YAML files, the key in
 * the database and every place another feature refers to an encounter.
 *
 * <p>Code works with {@code EncounterId} only; plain strings are converted at the edges (YAML mapping after
 * validation, database rows, persistent data and dialogue configuration) with {@link #of(String)} and back with
 * {@link #value()}.</p>
 *
 * @param value the identifier as written in the encounter definition; never blank
 */
public record EncounterId(String value) implements Comparable<EncounterId> {

    public EncounterId {
        Objects.requireNonNull(value, "value");
        if (value.isBlank()) {
            throw new IllegalArgumentException("encounter id must not be blank");
        }
    }

    public static EncounterId of(String value) {
        return new EncounterId(value);
    }

    @Override
    public int compareTo(EncounterId other) {
        return value.compareTo(other.value);
    }

    /** Returns the raw identifier, so log messages and formatted text stay unchanged. */
    @Override
    public String toString() {
        return value;
    }
}
