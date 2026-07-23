package de.htwsaar.stl.questplugin.quest.definition.exception;

public class QuestValidateException extends QuestException {
    public QuestValidateException(String message, Throwable cause) {
        super(message, cause);
    }
    public QuestValidateException(String message) {
        super(message);
    }
}
