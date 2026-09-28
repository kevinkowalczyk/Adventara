package de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.rewards;

/**
 * Contains all validation messages used for quest rewards.
 */
public final class RewardValidationMessages {

    private RewardValidationMessages() {
    }

    public static String questHasNoRewards() {
        return "Quest has no Rewards!";
    }

    public static String rewardHasNoName() {
        return "Reward \"\" has no name";
    }

    public static String rewardAmountMustBeGreaterThanZero(
            final String rewardName) {

        return "Reward \"" + rewardName + "\" has amount < 1!";
    }
}