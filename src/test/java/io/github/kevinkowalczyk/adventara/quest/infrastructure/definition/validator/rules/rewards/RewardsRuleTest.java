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
import org.junit.jupiter.api.Nested;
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

    @Nested
    class Validate {

        @Test
        void returnsNoErrorsForAValidReward() {
            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .isEmpty();
        }

        @Test
        void returnsNoErrorsForMultipleValidRewards() {
            // Arrange
            RewardConfig secondReward = new RewardConfig();
            secondReward.setName("SKILL_XP_FARMING");
            secondReward.setAmount(100);

            quest.setRewards(List.of(
                    testReward,
                    secondReward
            ));

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .isEmpty();
        }

        @Test
        void returnsErrorsForEachInvalidReward() {
            // Arrange
            RewardConfig invalidReward = new RewardConfig();
            invalidReward.setName(null);
            invalidReward.setAmount(0);

            quest.setRewards(List.of(
                    testReward,
                    invalidReward
            ));

            // Act
            List<ValidationResult> errors = validate();

            // Assert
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
                            assertThat(error.questId())
                                    .isEqualTo(QUEST_NAME)
                    );
        }

        @Test
        void reportsNameAndAmountErrorsTogether() {
            // Arrange
            testReward.setName(null);
            testReward.setAmount(0);

            // Act
            List<ValidationResult> errors = validate();

            // Assert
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
                            assertThat(error.questId())
                                    .isEqualTo(QUEST_NAME)
                    );
        }
    }

    @Nested
    class Names {

        @Test
        void acceptsBuiltInsAndDefinedItemsInAnyCase() {
            // Arrange
            RewardConfig item = new RewardConfig();
            item.setName("BREAD");
            RewardConfig xp = new RewardConfig();
            xp.setName("skill_xp_combat");
            quest.setRewards(List.of(testReward, item, xp));

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }

        @Test
        void rejectsRewardsThatAreNeitherBuiltInNorDefined() {
            // Arrange
            testReward.setName("goblin_gold");

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .singleElement()
                    .satisfies(error -> assertThat(error.message())
                            .isEqualTo(RewardValidationMessages.unknownReward("goblin_gold")));
        }

        @Test
        void rejectsARewardWithoutName() {
            // Arrange
            testReward.setName(null);

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .singleElement()
                    .satisfies(error -> {
                        assertThat(error.questId())
                                .isEqualTo(QUEST_NAME);

                        assertThat(error.message())
                                .isEqualTo(
                                        RewardValidationMessages
                                                .rewardHasNoName()
                                );
                    });
        }
    }

    @Nested
    class Amount {

        @Test
        void rejectsZero() {
            // Arrange
            testReward.setAmount(0);

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .singleElement()
                    .satisfies(error -> {
                        assertThat(error.questId())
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
        void rejectsANegativeAmount() {
            // Arrange
            testReward.setAmount(-1);

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .singleElement()
                    .satisfies(error -> {
                        assertThat(error.questId())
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
        void acceptsOne() {
            // Arrange
            testReward.setAmount(1);

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .isEmpty();
        }

        @Test
        void acceptsALargeAmount() {
            // Arrange
            testReward.setAmount(Integer.MAX_VALUE);

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .isEmpty();
        }
    }

    @Nested
    class QuestRewards {

        @Test
        void rejectsAnEmptyRewardList() {
            // Arrange
            quest.setRewards(List.of());

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .singleElement()
                    .satisfies(error -> {
                        assertThat(error.questId())
                                .isEqualTo(QUEST_NAME);

                        assertThat(error.message())
                                .isEqualTo(
                                        RewardValidationMessages
                                                .questHasNoRewards()
                                );
                    });
        }

        @Test
        void rejectsANullRewardList() {
            // Arrange
            quest.setRewards(null);

            // Act
            List<ValidationResult> errors = validate();

            // Assert
            assertThat(errors)
                    .singleElement()
                    .satisfies(error -> {
                        assertThat(error.questId())
                                .isEqualTo(QUEST_NAME);

                        assertThat(error.message())
                                .isEqualTo(
                                        RewardValidationMessages
                                                .questHasNoRewards()
                                );
                    });
        }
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
