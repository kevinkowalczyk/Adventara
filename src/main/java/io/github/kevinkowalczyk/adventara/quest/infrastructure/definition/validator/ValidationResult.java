package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator;

import org.jspecify.annotations.NonNull;

/**
 * Validation result containing the name of the affected quest and a
 * human-readable description of the validation error.
 *
 * @param file definition file of the quest, or null if unknown
 */
public record ValidationResult(String questId, String message, String file) {

    public ValidationResult(String questId, String message) {
        this(questId, message, null);
    }

    ValidationResult inFile(String sourceFile) {
        return new ValidationResult(questId, message, sourceFile);
    }

    @Override
    public @NonNull String toString() {
        return "Quest: " + questId + (file == null ? "" : " (" + file + ")") + " - " + message;
    }
}
