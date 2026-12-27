package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.name;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.ObjectiveConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CategoryRuleTest {

    private final CategoryRule rule = new CategoryRule();
    private final QuestConfig quest = new QuestConfig();

    @ParameterizedTest
    @CsvSource({
            "ENTITY_KILL, ENTITY_KILL, FIGHTING",
            "ENTITY_KILL, COMPLETE_ENCOUNTER, FIGHTING",
            "COMPLETE_ENCOUNTER, COMPLETE_ENCOUNTER, FIGHTING",
            "DISCOVER_STRUCTURE, DISCOVER_STRUCTURE, EXPLORATION",
            "BLOCK_BREAK, DELIVERY, FARMING"
    })
    void isDerivedFromObjectivesOfOneCategory(ObjectiveType first, ObjectiveType second, QuestType expected) {
        // Arrange
        objectives(first, second);

        // Act
        List<String> errors = validate();

        // Assert
        assertThat(errors).isEmpty();
        assertThat(quest.objectiveCategories()).containsExactly(expected);
    }

    @Test
    void isRequiredForObjectivesOfDifferentCategories() {
        // Arrange
        objectives(ObjectiveType.BLOCK_BREAK, ObjectiveType.ENTITY_KILL);

        // Act
        List<String> errors = validate();

        // Assert
        assertThat(errors).containsExactly("'category' is required because the objectives belong to different "
                + "categories [FARMING, FIGHTING]; set it to the one the quest should be listed under");
    }

    @Test
    void settlesObjectivesOfDifferentCategories() {
        // Arrange
        objectives(ObjectiveType.BLOCK_BREAK, ObjectiveType.ENTITY_KILL);
        quest.setCategory(QuestType.EXPLORATION);

        // Act
        List<String> errors = validate();

        // Assert
        assertThat(errors).isEmpty();
    }

    @Test
    void leavesMissingObjectivesAndTypesToTheirRule() {
        // Arrange
        Map<String, ObjectiveConfig> objectives = new LinkedHashMap<>();
        objectives.put("empty", null);
        objectives.put("untyped", new ObjectiveConfig());

        // Act
        List<String> withoutObjectives = validate();
        quest.setObjectives(objectives);
        List<String> withoutTypes = validate();

        // Assert
        assertThat(withoutObjectives).isEmpty();
        assertThat(withoutTypes).isEmpty();
    }

    private void objectives(ObjectiveType first, ObjectiveType second) {
        ObjectiveConfig one = new ObjectiveConfig();
        one.setType(first);
        ObjectiveConfig two = new ObjectiveConfig();
        two.setType(second);
        quest.setObjectives(Map.of("one", one, "two", two));
    }

    private List<String> validate() {
        ConfigProblems problems = new ConfigProblems();
        rule.validate(new QuestValidationContext(
                quest, List.of(quest), Set.of(), Set.of(), Set.of(), Set.of()), problems);
        return problems.lines();
    }
}
