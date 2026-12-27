package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.RequirementType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.RequirementConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.name.SimpleFieldsRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.requirement.RequirementTypeRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.requirement.RequirementValidationRule;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.requirement.UniqueNpcRequirementRule;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class QuestValidatorTest {

    private static final String CYCLE = "'requirements' can never be met because the required quests form a cycle";

    @Nested
    class Rules {

        @Test
        void reportTheProblemsOfAllQuests() {
            // Arrange
            QuestValidator validator = new QuestValidator(List.of(new SimpleFieldsRule()));

            // Act
            List<String> problems = validate(validator, quest("first"), quest("second"));

            // Assert
            assertThat(problems).hasSize(6)
                    .contains("first: 'name' must not be blank", "second: 'name' must not be blank");
        }

        @Test
        void reportAnEmptyRequirementOnceInsteadOfThrowing() {
            // Arrange
            QuestValidator validator = new QuestValidator(List.of(new RequirementTypeRule(),
                    new RequirementValidationRule(), new UniqueNpcRequirementRule()));
            QuestConfig quest = quest("first");
            quest.setRequirements(Arrays.asList((RequirementConfig) null));

            // Act
            List<String> problems = validate(validator, quest);

            // Assert
            assertThat(problems).containsExactly("first: 'requirements[1]' must not be empty");
        }
    }

    @Nested
    class Cycles {

        private final QuestValidator validator = new QuestValidator(List.of());

        @Test
        void acceptQuestsThatFollowEachOther() {
            // Act
            List<String> problems = validate(validator,
                    quest("first"), quest("second", "first"), quest("third", "second", "first"));

            // Assert
            assertThat(problems).isEmpty();
        }

        @Test
        void nameTheQuestsThatCanNeverUnlock() {
            // Act
            List<String> problems = validate(validator,
                    quest("first", "third"), quest("second", "first"), quest("third", "second"),
                    quest("self", "self"), quest("free"));

            // Assert
            assertThat(problems).containsExactly(
                    "first: " + CYCLE, "second: " + CYCLE, "third: " + CYCLE, "self: " + CYCLE);
        }
    }

    private static List<String> validate(QuestValidator validator, QuestConfig... quests) {
        return validator.validateAll(List.of(quests), List.of(), Set.of()).lines();
    }

    private static QuestConfig quest(String id, String... requiredQuests) {
        QuestConfig quest = new QuestConfig();
        quest.setId(id);
        quest.setRequirements(Stream.of(requiredQuests).map(QuestValidatorTest::requirement).toList());
        return quest;
    }

    private static RequirementConfig requirement(String quest) {
        RequirementConfig requirement = new RequirementConfig();
        requirement.setType(RequirementType.QUEST);
        requirement.setQuest(quest);
        return requirement;
    }
}
