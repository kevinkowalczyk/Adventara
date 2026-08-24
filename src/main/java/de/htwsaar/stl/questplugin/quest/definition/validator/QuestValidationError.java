package de.htwsaar.stl.questplugin.quest.definition.validator;

import org.jspecify.annotations.NonNull;

public record QuestValidationError(String questName, String message) {

    @Override
    public @NonNull String toString() {
        return "Quest: " + questName + " - " + message;
    }
}