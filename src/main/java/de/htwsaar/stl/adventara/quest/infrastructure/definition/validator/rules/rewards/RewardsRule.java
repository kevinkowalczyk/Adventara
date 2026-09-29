package de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.rewards;

import de.htwsaar.stl.adventara.quest.infrastructure.definition.config.QuestConfig;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.config.RewardConfig;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.ValidationResult;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Validates the rewards of a quest.
 *
 * <p>A quest must have at least one reward. Each reward must have a name
 * and a positive amount.</p>
 */
@Component
public class RewardsRule implements QuestValidationRule {

    @Override
    public List<ValidationResult> validate(
            final QuestValidationContext context) {

        final QuestConfig quest = context.quest();
        final List<RewardConfig> rewards = quest.getRewards();

        final List<ValidationResult> errors = new ArrayList<>();

        check(errors,
                CollectionUtils.isEmpty(rewards),
                quest,
                RewardValidationMessages.questHasNoRewards()
        );

        if (CollectionUtils.isEmpty(rewards)) {
            return errors;
        }

        for (RewardConfig reward : rewards) {
            check(errors,
                    reward.getName() == null,
                    quest,
                    RewardValidationMessages.rewardHasNoName()
            );

            check(errors,
                    reward.getAmount() < 1,
                    quest,
                    RewardValidationMessages
                            .rewardAmountMustBeGreaterThanZero(
                                    String.valueOf(reward.getName())
                            )
            );
        }

        return errors;
    }

    /**
     * Adds a validation error when the supplied condition is invalid.
     */
    private void check(
            final List<ValidationResult> errors,
            final boolean invalid,
            final QuestConfig quest,
            final String message) {

        if (invalid) {
            errors.add(new ValidationResult(
                    quest.getName(),
                    message
            ));
        }
    }
}
