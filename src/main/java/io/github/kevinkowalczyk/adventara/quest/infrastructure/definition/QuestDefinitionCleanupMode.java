package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition;

import java.util.Locale;

/**
 * Defines how the database registry is cleaned after loaded YAML quest
 * definitions have been synchronized.
 */
public enum QuestDefinitionCleanupMode {
    /** Keep every database definition, including definitions no longer loaded from YAML. */
    KEEP,
    /** Delete definitions that are currently marked as deprecated. */
    DELETE_DEPRECATED,
    /** Delete definitions whose stable key is absent from the current YAML snapshot. */
    DELETE_MISSING;

    public static QuestDefinitionCleanupMode fromConfigValue(String value) {
        if (value == null) {
            return KEEP;
        }

        return valueOf(value.trim().toUpperCase(Locale.ROOT));
    }
}