package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.name;

/**
 * Contains all validation messages used for quest validation.
 */
public final class QuestValidationMessages {

    private QuestValidationMessages() {
    }

    public static String questIdIsEmpty() {
        return "Quest id is empty!";
    }

    public static String questNameIsEmpty() {
        return "Quest name is empty!";
    }

    public static String questDescriptionIsEmpty() {
        return "Quest description is empty";
    }

    public static String questHasNoType() {
        return "Quest has no type!";
    }

    public static String questHasNoUniqueName() {
        return "Quest has no unique name";
    }
}