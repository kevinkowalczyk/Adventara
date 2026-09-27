package de.htwsaar.stl.questplugin.dialogue.domain.exception;

public class DialogueParseException extends DialogueException {
    public DialogueParseException(String message) {
        super(message);
    }

    public DialogueParseException(String message, Throwable cause) {
        super(message, cause);
    }
}
