package de.htwsaar.stl.questplugin.quests.exception;

public class QuestParseException extends QuestException {
    public QuestParseException(String message) {
        super(message);
    }
    public QuestParseException(String message, Throwable cause) {
        super(message, cause);
    }
}
