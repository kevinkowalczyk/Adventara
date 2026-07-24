package de.htwsaar.stl.questplugin.quest.definition.validator.rules;

import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidationError;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.Reward;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.List;

@Component
public class RewardsRule extends AbstractQuestValidationRule {
    @Override
    public List<QuestValidationError> validate(final Quest quest, final List<Quest> allQuests) {
        List<QuestValidationError> errors = new ArrayList<>();
        List<Reward> rewards = quest.getRewards();
        check(errors, CollectionUtils.isEmpty(rewards), quest.getName(), "Quest has no Rewards!");
        if  (!CollectionUtils.isEmpty(rewards)) {
            for (Reward reward : rewards) {
                check(errors, reward.getName() == null, quest.getName(), "Reward \"\" has no name");
                check(errors, reward.getAmount() < 1, quest.getName(), "Reward \"" + reward.getName() + "\" has amount < 1!");
            }
        }
        return errors;
    }
}