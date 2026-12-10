package io.github.kevinkowalczyk.adventara.npc.domain.model;

import java.util.Objects;

/**
 * Identifies an NPC, e.g. {@code farmer} from {@code npcs.yml}. It is the {@code id} in {@code npcs.yml}, the
 * {@code npc} property in quest YAML and every place another feature refers to an NPC.
 *
 * <p>Code works with {@code NpcId} only; plain strings are converted at the edges (YAML mapping, entity persistent
 * data and commands) with {@link #of(String)} and back with {@link #value()}.</p>
 *
 * @param value the identifier as written in the NPC definition; never blank
 */
public record NpcId(String value) implements Comparable<NpcId> {

    public NpcId {
        Objects.requireNonNull(value, "value");
        if (value.isBlank()) {
            throw new IllegalArgumentException("npc id must not be blank");
        }
    }

    public static NpcId of(String value) {
        return new NpcId(value);
    }

    @Override
    public int compareTo(NpcId other) {
        return value.compareTo(other.value);
    }

    /** Returns the raw identifier, so log messages and formatted text stay unchanged. */
    @Override
    public String toString() {
        return value;
    }
}
