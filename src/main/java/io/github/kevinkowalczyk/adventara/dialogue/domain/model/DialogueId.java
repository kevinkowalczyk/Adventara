package io.github.kevinkowalczyk.adventara.dialogue.domain.model;

import java.util.Objects;

/**
 * Identifies a dialogue definition, e.g. {@code elin_everyday}. It is the {@code id} in dialogue YAML files and the
 * entries of an NPC's {@code dialogues} list in {@code npcs.yml}.
 *
 * <p>Code works with {@code DialogueId} only; plain strings are converted at the edges (YAML mapping after
 * validation) with {@link #of(String)} and back with {@link #value()}.</p>
 *
 * @param value the identifier as written in the dialogue definition; never blank
 */
public record DialogueId(String value) implements Comparable<DialogueId> {

    public DialogueId {
        Objects.requireNonNull(value, "value");
        if (value.isBlank()) {
            throw new IllegalArgumentException("dialogue id must not be blank");
        }
    }

    public static DialogueId of(String value) {
        return new DialogueId(value);
    }

    @Override
    public int compareTo(DialogueId other) {
        return value.compareTo(other.value);
    }

    /** Returns the raw identifier, so log messages and formatted text stay unchanged. */
    @Override
    public String toString() {
        return value;
    }
}
