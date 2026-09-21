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

    public static String objectiveHasNoKey() {
        return "Objective \"\" has no key";
    }

    public static String objectiveHasNoTitle() {
        return "Objective \"\" has no title";
    }

    public static String objectiveHasNoTarget(final String key) {
        return "Objective \"" + key + "\" has no target";
    }

    public static String objectiveAmountMustBeGreaterThanZero(
            final String key) {

        return "Objective \"" + key + "\" has amount < 1";
    }

    public static String objectiveHasNoUniqueTitle(final String key) {
        return "Objective \"" + key + "\" has no unique title";
    }

    public static String objectiveHasNoUniqueTarget(final String key) {
        return "Objective \"" + key + "\" has no unique target";
    }
}
