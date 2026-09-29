package de.htwsaar.stl.adventara.quest.infrastructure.definition.exception;

public class QuestParseException extends QuestException {
    public QuestParseException(String message) {
        super(message);
    }
    public QuestParseException(String message, Throwable cause) {
        super(message, cause);
    }
}
