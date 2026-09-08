package de.htwsaar.stl.questplugin.quest.definition.validator;

import org.jspecify.annotations.NonNull;

/**
 * Validation result containing the name of the affected quest and a
 * human-readable description of the validation error.
 */
public record ValidationResult(String questName, String message) {

    @Override
    public @NonNull String toString() {
        return "Quest: " + questName + " - " + message;
    }
}