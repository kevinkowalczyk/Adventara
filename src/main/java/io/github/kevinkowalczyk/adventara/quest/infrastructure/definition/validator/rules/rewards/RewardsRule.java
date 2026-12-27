package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.rewards;

import io.github.kevinkowalczyk.adventara.quest.domain.enums.RewardType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItem;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import org.springframework.stereotype.Component;

/** Requires at least one reward, each built in or defined in {@code rewards.yml} and with a positive amount. */
@Component
public class RewardsRule implements QuestValidationRule {

    @Override
    public void validate(QuestValidationContext context, ConfigProblems problems) {
        problems.eachRequired("rewards", context.quest().getRewards(), (path, reward) -> {
            String name = reward.getName();
            if (problems.notBlank(path + ".name", name)) {
                problems.check(RewardType.builtIn(name).isPresent()
                                || context.rewardItemIds().contains(RewardItem.normalizeId(name)), path + ".name",
                        "is neither built in (MONEY, SKILL_XP_*) nor defined in rewards.yml: " + name);
            }
            problems.required(path + ".amount", reward.getAmount(), "must be positive", amount -> amount > 0);
        });
    }
}
