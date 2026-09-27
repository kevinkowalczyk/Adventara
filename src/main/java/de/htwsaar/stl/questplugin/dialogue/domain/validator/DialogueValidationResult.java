package de.htwsaar.stl.questplugin.dialogue.domain.validator;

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
