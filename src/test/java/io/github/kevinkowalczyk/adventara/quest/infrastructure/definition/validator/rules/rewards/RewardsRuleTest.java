package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.rewards;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.RewardsConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class RewardsRuleTest {

    private final RewardsRule rule = new RewardsRule();

    private QuestConfig quest;
    private RewardsConfig rewards;

    @BeforeEach
    void setUp() {
        quest = new QuestConfig();
        quest.setId("test_quest");
        rewards = new RewardsConfig();
        rewards.setMoney(10);
        quest.setRewards(rewards);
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
        void returnsNoErrorsForEveryKindOfReward() {
            // Arrange
            rewards.setItems(Map.of("BREAD", 2));
            rewards.setSkillXp(Map.of(SkillType.FARMING, 100));

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }

        @Test
        void returnsErrorsForEachInvalidReward() {
            // Arrange
            rewards.setMoney(0);
            rewards.setItems(Map.of("goblin_gold", 0));
            rewards.setSkillXp(Map.of(SkillType.COMBAT, -1));

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly(
                    "'rewards.items.goblin_gold' is not defined in rewards.yml: goblin_gold",
                    "'rewards.items.goblin_gold' must be positive, was 0",
                    "'rewards.money' must be positive, was 0",
                    "'rewards.skill-xp.COMBAT' must be positive, was -1");
        }

        @Test
        void reportsEmptyEntriesInsteadOfThrowing() {
            // Arrange
            Map<String, Integer> items = new LinkedHashMap<>();
            items.put("bread", null);
            items.put(null, 1);
            Map<SkillType, Integer> skillXp = new LinkedHashMap<>();
            skillXp.put(SkillType.MINING, null);
            rewards.setItems(items);
            rewards.setSkillXp(skillXp);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly(
                    "'rewards.items.bread' must not be empty",
                    "'rewards.items' must not have a blank key",
                    "'rewards.skill-xp.MINING' must not be empty");
        }
    }

    @Nested
    class QuestRewards {

        @Test
        void rejectsAQuestWithoutTheBlock() {
            // Arrange
            quest.setRewards(null);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'rewards' must not be empty");
        }

        @Test
        void rejectsABlockWithoutAnyEntry() {
            // Arrange
            rewards.setMoney(null);
            rewards.setItems(Map.of());

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).containsExactly("'rewards' must not be empty");
        }

        @Test
        void acceptsALargeAmount() {
            // Arrange
            rewards.setMoney(Integer.MAX_VALUE);

            // Act
            List<String> errors = validate();

            // Assert
            assertThat(errors).isEmpty();
        }
    }

    private List<String> validate() {
        ConfigProblems problems = new ConfigProblems();
        rule.validate(new QuestValidationContext(
                quest, List.of(quest), Set.of("test_quest"), Set.of(), Set.of("bread"), Set.of()), problems);
        return problems.lines();
    }
}
