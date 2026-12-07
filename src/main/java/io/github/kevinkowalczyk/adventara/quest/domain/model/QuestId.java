package io.github.kevinkowalczyk.adventara.quest.domain.model;

import java.util.Objects;

/**
 * Identifies a quest definition, e.g. {@code lumberjack_1}. It is the key in quest YAML files, the
 * database and every place another feature refers to a quest.
 *
 * <p>Code works with {@code QuestId} only; plain strings are converted at the edges (YAML parsing,
 * database rows, commands and item data) with {@link #of(String)} and back with {@link #value()}.</p>
 *
 * @param value the identifier as written in the quest definition; never blank
 */
public record QuestId(String value) implements Comparable<QuestId> {

    public QuestId {
        Objects.requireNonNull(value, "value");
        if (value.isBlank()) {
            throw new IllegalArgumentException("quest id must not be blank");
        }
    }

    public static QuestId of(String value) {
        return new QuestId(value);
    }

    @Override
    public int compareTo(QuestId other) {
        return value.compareTo(other.value);
    }

    /** Returns the raw identifier, so log messages and formatted text stay unchanged. */
    @Override
    public String toString() {
        return value;
    }
}
