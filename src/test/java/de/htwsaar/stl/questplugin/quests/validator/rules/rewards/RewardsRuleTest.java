package de.htwsaar.stl.questplugin.quests.validator.rules.rewards;

import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidationContext;
import de.htwsaar.stl.questplugin.quest.definition.validator.ValidationResult;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.rewards.RewardValidationMessages;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.rewards.RewardsRule;
import de.htwsaar.stl.questplugin.quest.enums.QuestType;
import de.htwsaar.stl.questplugin.quest.enums.RewardType;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.Reward;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class RewardsRuleTest {

    private static final String QUEST_NAME = "TestQuest";

    private final RewardsRule rule = new RewardsRule();

    private Quest quest;
    private Reward testReward;

    @BeforeEach
    void setUp() {
        quest = new Quest();
        quest.setName(QUEST_NAME);
        quest.setDescription("Build 10 wood");
        quest.setQuestType(QuestType.FARMING);

        testReward = new Reward();
        testReward.setName(RewardType.MONEY);
        testReward.setAmount(10);

        quest.setRewards(List.of(testReward));
    }

    @Test
    void validate_validRewardShouldReturnNoErrors() {
        List<ValidationResult> errors = validate();

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_rewardWithoutNameShouldReturnValidationError() {
        testReward.setName(null);

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questName())
                            .isEqualTo(QUEST_NAME);

                    assertThat(error.message())
                            .isEqualTo(
                                    RewardValidationMessages
                                            .rewardHasNoName()
                            );
                });
    }

    @Test
    void validate_rewardAmountZeroShouldReturnValidationError() {
        testReward.setAmount(0);

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questName())
                            .isEqualTo(QUEST_NAME);

                    assertThat(error.message())
                            .isEqualTo(
                                    RewardValidationMessages
                                            .rewardAmountMustBeGreaterThanZero(
                                                    String.valueOf(testReward.getName())
                                            )
                            );
                });
    }

    @Test
    void validate_rewardNegativeAmountShouldReturnValidationError() {
        testReward.setAmount(-1);

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questName())
                            .isEqualTo(QUEST_NAME);

                    assertThat(error.message())
                            .isEqualTo(
                                    RewardValidationMessages
                                            .rewardAmountMustBeGreaterThanZero(
                                                    String.valueOf(testReward.getName())
                                            )
                            );
                });
    }

    @Test
    void validate_rewardAmountOneShouldReturnNoErrors() {
        testReward.setAmount(1);

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_rewardWithLargeAmountShouldReturnNoErrors() {
        testReward.setAmount(Integer.MAX_VALUE);

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_questWithoutRewardsShouldReturnValidationError() {
        quest.setRewards(List.of());

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questName())
                            .isEqualTo(QUEST_NAME);

                    assertThat(error.message())
                            .isEqualTo(
                                    RewardValidationMessages
                                            .questHasNoRewards()
                            );
                });
    }

    @Test
    void validate_questWithNullRewardsShouldReturnValidationError() {
        quest.setRewards(null);

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questName())
                            .isEqualTo(QUEST_NAME);

                    assertThat(error.message())
                            .isEqualTo(
                                    RewardValidationMessages
                                            .questHasNoRewards()
                            );
                });
    }

    @Test
    void validate_rewardWithoutNameAndInvalidAmountShouldReturnTwoValidationErrors() {
        testReward.setName(null);
        testReward.setAmount(0);

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .hasSize(2)
                .extracting(ValidationResult::message)
                .containsExactlyInAnyOrder(
                        RewardValidationMessages.rewardHasNoName(),
                        RewardValidationMessages
                                .rewardAmountMustBeGreaterThanZero(null)
                );

        assertThat(errors)
                .allSatisfy(error ->
                        assertThat(error.questName())
                                .isEqualTo(QUEST_NAME)
                );
    }

    @Test
    void validate_multipleValidRewardsShouldReturnNoErrors() {
        Reward secondReward = new Reward();
        secondReward.setName(RewardType.SKILL_XP_FARMING);
        secondReward.setAmount(100);

        quest.setRewards(List.of(
                testReward,
                secondReward
        ));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_multipleRewardsShouldReturnErrorsForEachInvalidReward() {
        Reward invalidReward = new Reward();
        invalidReward.setName(null);
        invalidReward.setAmount(0);

        quest.setRewards(List.of(
                testReward,
                invalidReward
        ));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .hasSize(2)
                .extracting(ValidationResult::message)
                .containsExactlyInAnyOrder(
                        RewardValidationMessages.rewardHasNoName(),
                        RewardValidationMessages
                                .rewardAmountMustBeGreaterThanZero(null)
                );

        assertThat(errors)
                .allSatisfy(error ->
                        assertThat(error.questName())
                                .isEqualTo(QUEST_NAME)
                );
    }

    private List<ValidationResult> validate() {
        return rule.validate(createContext());
    }

    private QuestValidationContext createContext() {
        return new QuestValidationContext(
                quest,
                List.of(quest),
                Set.of(quest.getName()),
                Set.of()
        );
    }
}