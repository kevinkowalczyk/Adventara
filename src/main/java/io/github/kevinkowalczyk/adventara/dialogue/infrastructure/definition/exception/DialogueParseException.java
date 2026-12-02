package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.exception;

import io.github.kevinkowalczyk.adventara.dialogue.domain.exception.DialogueException;

public class DialogueParseException extends DialogueException {
    public DialogueParseException(String message) {
        super(message);
    }

    public DialogueParseException(String message, Throwable cause) {
        super(message, cause);
    }
}
