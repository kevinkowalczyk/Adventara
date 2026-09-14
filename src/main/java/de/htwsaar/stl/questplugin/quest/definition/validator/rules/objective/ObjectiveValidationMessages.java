package de.htwsaar.stl.questplugin.quest.definition.validator.rules.objective;

/**
 * Contains all validation messages used for quest objectives.
 */
public final class ObjectiveValidationMessages {

    private ObjectiveValidationMessages() {
    }

    public static String questHasNoObjectives() {
        return "Quest has no objectives!";
    }

    public static String objectiveHasNoTitle() {
        return "Objective \"\" has no title";
    }

    public static String objectiveHasNoTarget(final String title) {
        return "Objective \"" + title + "\" has no target";
    }

    public static String objectiveAmountMustBeGreaterThanZero(
            final String title) {

        return "Objective \"" + title + "\" has amount < 1";
    }

    public static String objectiveHasNoUniqueTitle(final String title) {
        return "Objective \"" + title + "\" has no unique title";
    }

    public static String objectiveHasNoUniqueTarget(final String title) {
        return "Objective \"" + title + "\" has no unique target";
    }
}
