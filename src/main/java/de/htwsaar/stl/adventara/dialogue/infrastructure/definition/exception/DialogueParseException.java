package de.htwsaar.stl.adventara.dialogue.infrastructure.definition.exception;

import de.htwsaar.stl.adventara.dialogue.domain.exception.DialogueException;

public class DialogueParseException extends DialogueException {
    public DialogueParseException(String message) {
        super(message);
    }

    public DialogueParseException(String message, Throwable cause) {
        super(message, cause);
    }
}
