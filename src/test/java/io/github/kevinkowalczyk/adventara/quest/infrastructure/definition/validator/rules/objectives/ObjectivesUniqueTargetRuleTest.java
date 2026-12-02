package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objectives;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.ObjectiveConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.ValidationResult;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectiveValidationMessages;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective.ObjectivesUniqueTargetRule;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ObjectivesUniqueTargetRuleTest {

    private static final String QUEST_NAME = "TestQuest";

    private final ObjectivesUniqueTargetRule rule =
            new ObjectivesUniqueTargetRule();

    private QuestConfig quest;

    @BeforeEach
    void setUp() {
        quest = new QuestConfig();
        quest.setName(QUEST_NAME);
        quest.setObjectives(new ArrayList<>());
    }

    @Test
    void validate_nullObjectivesShouldReturnNoErrors() {
        quest.setObjectives(null);

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_emptyObjectivesShouldReturnNoErrors() {
        quest.setObjectives(List.of());

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_uniqueTargetsShouldReturnNoErrors() {
        quest.setObjectives(List.of(
                objective("Kill Spiders", "minecraft:spider"),
                objective("Kill Goblins", "minecraft:zombie")
        ));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_duplicateTargetShouldReturnErrorForEachDuplicateObjective() {
        quest.setObjectives(List.of(
                objective("Kill Spiders", "minecraft:spider"),
                objective("Kill More Spiders", "minecraft:spider")
        ));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .hasSize(2)
                .extracting(ValidationResult::message)
                .containsExactly(
                        ObjectiveValidationMessages
                                .objectiveHasNoUniqueTarget("Kill Spiders"),
                        ObjectiveValidationMessages
                                .objectiveHasNoUniqueTarget(
                                        "Kill More Spiders"
                                )
                );

        assertThat(errors)
                .allSatisfy(error ->
                        assertThat(error.questKey())
                                .isEqualTo(QUEST_NAME)
                );
    }

    @Test
    void validate_nullTargetShouldBeIgnored() {
        quest.setObjectives(List.of(
                objective("Objective 1", null),
                objective("Objective 2", null)
        ));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_singleNullTargetShouldBeIgnored() {
        quest.setObjectives(List.of(
                objective("Objective 1", null),
                objective("Objective 2", "minecraft:spider")
        ));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .isEmpty();
    }

    @Test
    void validate_multipleDuplicateTargetsShouldReturnAllErrors() {
        quest.setObjectives(List.of(
                objective("Spider 1", "minecraft:spider"),
                objective("Spider 2", "minecraft:spider"),
                objective("Goblin 1", "minecraft:zombie"),
                objective("Goblin 2", "minecraft:zombie")
        ));

        List<ValidationResult> errors = validate();

        assertThat(errors)
                .hasSize(4)
                .extracting(ValidationResult::message)
                .containsExactlyInAnyOrder(
                        ObjectiveValidationMessages
                                .objectiveHasNoUniqueTarget("Spider 1"),
                        ObjectiveValidationMessages
                                .objectiveHasNoUniqueTarget("Spider 2"),
                        ObjectiveValidationMessages
                                .objectiveHasNoUniqueTarget("Goblin 1"),
                        ObjectiveValidationMessages
                                .objectiveHasNoUniqueTarget("Goblin 2")
                );
    }

    @Test
    void validate_ShouldIgnoreDeliveryTargetsWhenCountingUnrestrictedObjectives() {
        // Arrange
        ObjectiveConfig delivery = objective("Delivery", "minecraft:zombie");
        delivery.setType(ObjectiveType.DELIVERY);
        quest.setObjectives(List.of(delivery, objective("Kill", "minecraft:zombie")));

        // Act
        List<ValidationResult> errors = validate();

        // Assert
        assertThat(errors).isEmpty();
    }

    private ObjectiveConfig objective(
            String title,
            String target) {

        ObjectiveConfig objective = new ObjectiveConfig();
        objective.setTitle(title);
        objective.setType(ObjectiveType.ENTITY_KILL);
        objective.setTarget(target);
        objective.setAmount(1);
        return objective;
    }

    private List<ValidationResult> validate() {
        return rule.validate(createContext());
    }

    private QuestValidationContext createContext() {
        return new QuestValidationContext(
                quest,
                List.of(quest),
                Set.of(QUEST_NAME),
                Set.of(), Set.of()
        );
    }
}
