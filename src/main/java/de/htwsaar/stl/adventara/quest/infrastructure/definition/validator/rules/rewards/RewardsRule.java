package de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.rewards;

import de.htwsaar.stl.adventara.quest.domain.enums.RewardType;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.config.QuestConfig;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.config.RewardConfig;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.ValidationResult;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import de.htwsaar.stl.adventara.quest.rewards.domain.RewardItem;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Validates the rewards of a quest.
 *
 * <p>A quest must have at least one reward. Each reward must have a name
 * that is a built-in reward or an item of {@code rewards.yml}, and a positive amount.</p>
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
            boolean unnamed = StringUtils.isBlank(reward.getName());
            check(errors,
                    unnamed,
                    quest,
                    RewardValidationMessages.rewardHasNoName()
            );

            check(errors,
                    !unnamed && RewardType.builtIn(reward.getName()).isEmpty()
                            && !context.rewardItemIds().contains(RewardItem.normalizeId(reward.getName())),
                    quest,
                    RewardValidationMessages.unknownReward(reward.getName())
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
