package io.github.kevinkowalczyk.adventara.shared.infrastructure.definition;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/**
 * Collects what is wrong in the definition files, so whoever edits them reads everything at once and not one
 * problem per start. One problem is one line that names the file, the definition and the path in it, e.g.
 * {@code quests/stones.yml (stones): 'objectives[1].npc' does not exist: captain}.
 */
public final class ConfigProblems {

    /** Keeps the order of the checks and drops a problem that two checks find. */
    private final Set<String> lines;
    private final String prefix;

    public ConfigProblems() {
        this(new LinkedHashSet<>(), "");
    }

    private ConfigProblems(Set<String> lines, String prefix) {
        this.lines = lines;
        this.prefix = prefix;
    }

    /** @return a view on this collector for a file that holds many definitions; the paths name them */
    public ConfigProblems in(String file) {
        return new ConfigProblems(lines, file + ": ");
    }

    /**
     * @param file definition file, or null if unknown
     * @param id   ID of the definition; may be missing, because that is a problem of its own
     * @return a view on this collector whose problems name one definition
     */
    public ConfigProblems in(String file, String id) {
        String name = isBlank(id) ? "<unknown>" : id;
        return in(file == null ? name : file + " (" + name + ")");
    }

    /** Adds a problem of the file or definition of this view as a whole. */
    public void addWithoutPath(String problem) {
        lines.add(prefix + problem);
    }

    /** @param path where in the definition, e.g. {@code waves[1].enemies}; lists count from 1 */
    public void add(String path, String problem) {
        lines.add(prefix + "'" + path + "' " + problem);
    }

    public void check(boolean valid, String path, String problem) {
        if (!valid) {
            add(path, problem);
        }
    }

    /** @return whether there is a text, so the caller can go on checking it */
    public boolean notBlank(String path, String value) {
        check(!isBlank(value), path, "must not be blank");
        return !isBlank(value);
    }

    /**
     * Checks the exact name of an enum constant.
     *
     * @return the constant, or null if the value is missing or unknown
     */
    public <E extends Enum<E>> E constant(String path, Class<E> type, String value) {
        if (!notBlank(path, value)) {
            return null;
        }
        for (E constant : type.getEnumConstants()) {
            if (constant.name().equals(value)) {
                return constant;
            }
        }
        add(path, "is unknown: " + value + " (valid: " + Arrays.toString(type.getEnumConstants()) + ")");
        return null;
    }

    /**
     * A number that must be there.
     *
     * @param value what the file has; null if the key is missing
     * @param rule  what {@code valid} asks for, e.g. "must be positive"
     * @param valid only asked for a finite number
     */
    public <T extends Number> void required(String path, T value, String rule, Predicate<T> valid) {
        check(value != null, path, "is required");
        optional(path, value, rule, valid);
    }

    /** Like {@link #required}, but the key may be left out. NaN and infinity never satisfy a rule. */
    public <T extends Number> void optional(String path, T value, String rule, Predicate<T> valid) {
        check(value == null || Double.isFinite(value.doubleValue()) && valid.test(value), path,
                rule + ", was " + value);
    }

    /**
     * Checks every entry of a list that may be missing or empty.
     *
     * @param entryCheck gets the path of the entry, e.g. {@code waves[1]}, and the entry; not called for an
     *                   entry without any content, which is a problem itself
     */
    public <T> void each(String path, List<T> entries, BiConsumer<String, T> entryCheck) {
        if (entries == null) {
            return;
        }
        for (int index = 0; index < entries.size(); index++) {
            String where = path + "[" + (index + 1) + "]";
            T entry = entries.get(index);
            if (entry == null) {
                add(where, "must not be empty");
            } else {
                entryCheck.accept(where, entry);
            }
        }
    }

    /** Like {@link #each}, but the list needs at least one entry. */
    public <T> void eachRequired(String path, List<T> entries, BiConsumer<String, T> entryCheck) {
        check(entries != null && !entries.isEmpty(), path, "must not be empty");
        each(path, entries, entryCheck);
    }

    /** Gets the path of a map entry, e.g. {@code objectives.stone}, its key and its value. */
    @FunctionalInterface
    public interface EntryCheck<K, V> {
        void check(String path, K key, V value);
    }

    /**
     * Checks every entry of a map that may be missing or empty.
     *
     * @param entryCheck not called for an entry without a key or without any content, which is a problem itself
     */
    public <K, V> void eachEntry(String path, Map<K, V> entries, EntryCheck<K, V> entryCheck) {
        if (entries == null) {
            return;
        }
        entries.forEach((key, value) -> {
            if (key == null || isBlank(key.toString())) {
                add(path, "must not have a blank key");
            } else if (value == null) {
                add(path + "." + key, "must not be empty");
            } else {
                entryCheck.check(path + "." + key, key, value);
            }
        });
    }

    /**
     * @param summary what failed, e.g. "Quest validation failed"
     * @throws InvalidDefinitionException with every problem, if there is one
     */
    public void throwIfAny(String summary) {
        if (!lines.isEmpty()) {
            throw new InvalidDefinitionException(summary, lines());
        }
    }

    /** @return every problem found so far, by all views on this collector, in the order of the checks */
    public List<String> lines() {
        return List.copyOf(lines);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
