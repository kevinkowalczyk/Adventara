package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.rewards;

import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.RewardsConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItem;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import org.springframework.stereotype.Component;

/**
 * Requires at least one reward. Items must be defined in {@code rewards.yml}, and every amount must be
 * positive.
 */
@Component
public class RewardsRule implements QuestValidationRule {

    @Override
    public void validate(QuestValidationContext context, ConfigProblems problems) {
        RewardsConfig rewards = context.quest().getRewards();
        if (rewards == null || isEmpty(rewards)) {
            problems.add("rewards", "must not be empty");
            return;
        }
        problems.eachEntry("rewards.items", rewards.getItems(), (path, id, amount) -> {
            problems.check(context.rewardItemIds().contains(RewardItem.normalizeId(id)), path,
                    "is not defined in rewards.yml: " + id);
            problems.required(path, amount, "must be positive", value -> value > 0);
        });
        problems.optional("rewards.money", rewards.getMoney(), "must be positive", value -> value > 0);
        problems.eachEntry("rewards.skill-xp", rewards.getSkillXp(), (path, skill, amount) ->
                problems.required(path, amount, "must be positive", value -> value > 0));
    }

    private static boolean isEmpty(RewardsConfig rewards) {
        return (rewards.getItems() == null || rewards.getItems().isEmpty()) && rewards.getMoney() == null
                && (rewards.getSkillXp() == null || rewards.getSkillXp().isEmpty());
    }
}
