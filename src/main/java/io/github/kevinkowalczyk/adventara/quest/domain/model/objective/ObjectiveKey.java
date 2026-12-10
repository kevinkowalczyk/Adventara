package io.github.kevinkowalczyk.adventara.quest.domain.model.objective;

import java.util.Objects;

/**
 * Identifies an objective within its quest, e.g. {@code fresh_timber} in {@code A_Lumberjacks_Day.yml}. It is the
 * {@code key} of an objective in quest YAML, the {@code objective_key} column of quest progress and the key of the
 * progress and milestone maps.
 *
 * <p>An objective key is unique only within one quest, so it is always used together with a {@code QuestId}.
 * Code works with {@code ObjectiveKey} only; plain strings are converted at the edges (YAML mapping after
 * validation, database rows) with {@link #of(String)} and back with {@link #value()}.</p>
 *
 * @param value the key as written in the quest definition; never blank
 */
public record ObjectiveKey(String value) implements Comparable<ObjectiveKey> {

    public ObjectiveKey {
        Objects.requireNonNull(value, "value");
        if (value.isBlank()) {
            throw new IllegalArgumentException("objective key must not be blank");
        }
    }

    public static ObjectiveKey of(String value) {
        return new ObjectiveKey(value);
    }

    @Override
    public int compareTo(ObjectiveKey other) {
        return value.compareTo(other.value);
    }

    /** Returns the raw key, so log messages and formatted text stay unchanged. */
    @Override
    public String toString() {
        return value;
    }
}
