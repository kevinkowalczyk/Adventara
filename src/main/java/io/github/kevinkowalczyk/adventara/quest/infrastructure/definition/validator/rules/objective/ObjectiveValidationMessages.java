package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective;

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

    public static String deliveryHasNoNpc(final String key) {
        return "Delivery objective \"" + key + "\" has no NPC";
    }

    public static String deliveryNpcDoesNotExist(final String key, final String npcId) {
        return "Delivery objective \"" + key + "\" references an NPC that does not exist: " + npcId;
    }

    public static String deliveryHasNoItem(final String key) {
        return "Delivery objective \"" + key + "\" has no item";
    }

    public static String objectiveHasUnexpectedField(final String key, final String field) {
        return "Objective \"" + key + "\" must not define " + field;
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
