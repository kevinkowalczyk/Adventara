package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator;

import lombok.NonNull;

/** @param file definition file of the dialogue, or null if unknown */
public record DialogueValidationResult(String dialogueId, String message, String file) {

    public DialogueValidationResult(String dialogueId, String message) {
        this(dialogueId, message, null);
    }

    DialogueValidationResult inFile(String sourceFile) {
        return new DialogueValidationResult(dialogueId, message, sourceFile);
    }

    @Override
    public @NonNull String toString() {
        return "Dialogue: " + dialogueId + (file == null ? "" : " (" + file + ")") + " - " + message;
    }
}
