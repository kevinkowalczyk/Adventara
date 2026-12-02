package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.rewards;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.RewardConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.ValidationResult;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RewardsRuleTest {

    private static final String QUEST_KEY = "test_quest";
    private static final String QUEST_NAME = "TestQuest";

    private final RewardsRule rule = new RewardsRule();

    private QuestConfig quest;
    private RewardConfig testReward;

    @BeforeEach
    void setUp() {
        quest = new QuestConfig();
        quest.setId(QUEST_KEY);
        quest.setName(QUEST_NAME);
        quest.setDescription("Break 10 wood");
        quest.setQuestType(QuestType.FARMING);

        testReward = new RewardConfig();
        testReward.setName("MONEY");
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
    void validate_ShouldAcceptBuiltInsAndDefinedItemsInAnyCase() {
        RewardConfig item = new RewardConfig();
        item.setName("BREAD");
        RewardConfig xp = new RewardConfig();
        xp.setName("skill_xp_combat");
        quest.setRewards(List.of(testReward, item, xp));

        assertThat(validate()).isEmpty();
    }

    @Test
    void validate_ShouldRejectRewardsThatAreNeitherBuiltInNorDefined() {
        testReward.setName("goblin_gold");

        assertThat(validate())
                .singleElement()
                .satisfies(error -> assertThat(error.message())
                        .isEqualTo(RewardValidationMessages.unknownReward("goblin_gold")));
    }

    @Test
    void validate_rewardWithoutNameShouldReturnValidationError() {
        testReward.setName(null);

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .singleElement()
                .satisfies(error -> {
                    assertThat(error.questKey())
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
                    assertThat(error.questKey())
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
                    assertThat(error.questKey())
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
                    assertThat(error.questKey())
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
                    assertThat(error.questKey())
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
                        assertThat(error.questKey())
                                .isEqualTo(QUEST_NAME)
                );
    }

    @Test
    void validate_multipleValidRewardsShouldReturnNoErrors() {
        RewardConfig secondReward = new RewardConfig();
        secondReward.setName("SKILL_XP_FARMING");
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
        RewardConfig invalidReward = new RewardConfig();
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
                        assertThat(error.questKey())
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
                Set.of(quest.getId()),
                Set.of(), Set.of("bread")
        );
    }
}
