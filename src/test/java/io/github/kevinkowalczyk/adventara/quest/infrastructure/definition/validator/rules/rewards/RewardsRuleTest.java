package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.rewards;

import java.util.Arrays;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.RewardConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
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
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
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
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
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
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactlyInAnyOrder(
                    "'rewards[2].name' must not be blank",
                    "'rewards[2].amount' must be positive, was 0");
        }

        @Test
        void reportsNameAndAmountErrorsTogether() {
            // Arrange
            testReward.setName(null);
            testReward.setAmount(0);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactlyInAnyOrder(
                    "'rewards[1].name' must not be blank",
                    "'rewards[1].amount' must be positive, was 0");
        }

        @Test
        void reportsAnEmptyEntryInsteadOfThrowing() {
            // Arrange
            quest.setRewards(Arrays.asList(testReward, null));

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'rewards[2]' must not be empty");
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
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }

        @Test
        void rejectsRewardsThatAreNeitherBuiltInNorDefined() {
            // Arrange
            testReward.setName("goblin_gold");

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly(
                    "'rewards[1].name' is neither built in (MONEY, SKILL_XP_*) nor defined in rewards.yml: goblin_gold");
        }

        @Test
        void rejectsARewardWithoutName() {
            // Arrange
            testReward.setName(null);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'rewards[1].name' must not be blank");
        }
    }

    @Nested
    class Amount {

        @Test
        void rejectsZero() {
            // Arrange
            testReward.setAmount(0);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'rewards[1].amount' must be positive, was 0");
        }

        @Test
        void rejectsANegativeAmount() {
            // Arrange
            testReward.setAmount(-1);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'rewards[1].amount' must be positive, was -1");
        }

        @Test
        void acceptsOne() {
            // Arrange
            testReward.setAmount(1);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }

        @Test
        void acceptsALargeAmount() {
            // Arrange
            testReward.setAmount(Integer.MAX_VALUE);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }
    }

    @Nested
    class QuestRewards {

        @Test
        void rejectsAnEmptyRewardList() {
            // Arrange
            quest.setRewards(List.of());

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'rewards' must not be empty");
        }

        @Test
        void rejectsANullRewardList() {
            // Arrange
            quest.setRewards(null);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'rewards' must not be empty");
        }
    }

    private List<String> validate() {
        ConfigProblems problems = new ConfigProblems();
        rule.validate(createContext(), problems);
        return problems.lines();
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
