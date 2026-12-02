package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator;

import lombok.NonNull;

public record DialogueValidationResult(
        String dialogueId,
        String message
) {

    @Override
    public @NonNull String toString() {
        return "Dialogue: " + dialogueId + " - " + message;
    }

}
