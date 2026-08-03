package de.htwsaar.stl.questplugin.quests.validator.rules;

import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidationError;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.RewardsRule;
import de.htwsaar.stl.questplugin.quest.enums.QuestType;
import de.htwsaar.stl.questplugin.quest.enums.RewardType;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.Reward;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RewardsRuleTest {

    Quest quest;
    Reward testReward;

    @BeforeEach
    void setUp() {

        quest = new Quest();
        quest.setName("TestQuest");
        quest.setDescription("Baue 10 Holz ab");
        quest.setQuestType(QuestType.FARMING);

        testReward = new Reward();
        testReward.setName(RewardType.MONEY);
        testReward.setAmount(10);

        quest.setRewards(List.of(testReward));

    }

    @Test
    void validate_validRewardShouldReturnEmptyListOfValidationErrors() {
        List<QuestValidationError> errors = new RewardsRule().validate(quest, List.of(quest));
        assertTrue(errors.isEmpty());

    }

    @Test
    void validate_rewardWithoutNameShouldReturnListWithValidationError() {
        testReward.setName(null);
        List<QuestValidationError> errors = new RewardsRule().validate(quest, List.of(quest));
        assertEquals(1, errors.size());
        assertEquals("Reward \"\" has no name", errors.get(0).message());

    }

    @Test
    void validate_rewardAmountLessThan1ShouldReturnListWithValidationError() {
        testReward.setAmount(0);
        List<QuestValidationError> errors = new RewardsRule().validate(quest, List.of(quest));
        assertEquals(1, errors.size());
        assertEquals("Reward \"" + testReward.getName() + "\" has amount < 1!", errors.get(0).message());
    }

    @Test
    void validate_rewardAmountEquals1ShouldReturnEmptyListOfValidationErrors() {
        testReward.setAmount(1);
        List<QuestValidationError> errors = new RewardsRule().validate(quest, List.of(quest));
        assertTrue(errors.isEmpty());
    }

    @Test
    void validate_questWithoutRewardShouldReturnListWithValidationError() {
        quest.setRewards(List.of());
        List<QuestValidationError> errors = new RewardsRule().validate(quest, List.of(quest));
        assertEquals(1, errors.size());
        assertEquals("Quest has no Rewards!", errors.get(0).message());
    }

    @Test
    void validate_rewardWithoutNameAndAmountLessThan1ShouldReturnListWithTwoValidationErrors() {
        testReward.setName(null);
        testReward.setAmount(0);
        List<QuestValidationError> errors = new RewardsRule().validate(quest, List.of(quest));
        assertEquals(2, errors.size());

    }
}

