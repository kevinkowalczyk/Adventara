package de.htwsaar.stl.questplugin.dialogue.domain.exception;

public class DialogueException extends RuntimeException {
    public DialogueException(String message) {
        super(message);
    }

    public DialogueException(String message, Throwable cause) {
        super(message, cause);
    }
}
