package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator;

import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static io.github.kevinkowalczyk.adventara.dialogue.DialogueConfigBuilder.acceptQuestChoice;
import static io.github.kevinkowalczyk.adventara.dialogue.DialogueConfigBuilder.actionChoice;
import static io.github.kevinkowalczyk.adventara.dialogue.DialogueConfigBuilder.dialogue;
import static io.github.kevinkowalczyk.adventara.dialogue.DialogueConfigBuilder.nextChoice;
import static io.github.kevinkowalczyk.adventara.dialogue.DialogueConfigBuilder.startEncounterChoice;
import static io.github.kevinkowalczyk.adventara.dialogue.DialogueConfigBuilder.validDialogue;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueAction;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueChoiceConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueConditionConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueNodeConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.EncounterStatusDefinitionConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.QuestStatusDefinitionConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.SkillStatusDefinitionConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules.DialogueConditionsRule;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules.DialogueEncountersRule;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules.DialogueIdentityRule;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules.DialogueNodesRule;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

class DialogueValidatorTest {

    private final DialogueValidator validator =
            new DialogueValidator(List.of(
                    new DialogueIdentityRule(),
                    new DialogueNodesRule(),
                    new DialogueConditionsRule(), new DialogueEncountersRule()
            ));

    @Nested
    class EncounterActions {

        @Test
        void acceptsAnEncounterWithoutAQuest() {
            // Arrange
            DialogueConfig dialogue = dialogue("farmer_help").startingAt("greeting")
                    .node("greeting", "Help me!", startEncounterChoice("Yes", "farmer_rescue"))
                    .build();

            // Act
            var errors = validate(List.of(dialogue), Set.of(), Set.of("farmer_rescue"));

            // Assert
            assertThat(errors).isEmpty();
        }

        @Test
        void reportsUnknownEncounterReference() {
            // Arrange
            DialogueConfig dialogue = dialogue("farmer_help").startingAt("greeting")
                    .node("greeting", "Help me!", startEncounterChoice("Yes", "missing"))
                    .build();

            // Act
            var errors = validate(List.of(dialogue), Set.of(), Set.of("farmer_rescue"));

            // Assert
            assertThat(messages(errors)).containsExactly(
                    "'nodes.greeting.choices[1].encounter' does not exist: missing");
        }

        @Test
        void requiresEncounterForStartAction() {
            // Arrange
            DialogueConfig dialogue = dialogue("farmer_help").startingAt("greeting")
                    .node("greeting", "Help me!", actionChoice("Yes", DialogueAction.START_ENCOUNTER))
                    .build();

            // Act
            var errors = validate(List.of(dialogue), Set.of(), Set.of("farmer_rescue"));

            // Assert
            assertThat(messages(errors)).containsExactly(
                    "'nodes.greeting.choices[1].encounter' is required for START_ENCOUNTER");
        }

        @ParameterizedTest
        @ValueSource(strings = {"", " "})
        void rejectsBlankEncounterIds(String id) {
            // Arrange
            DialogueConfig dialogue = dialogue("farmer_help").startingAt("greeting")
                    .node("greeting", "Help me!", startEncounterChoice("Yes", id)).build();

            // Act
            var errors = validate(List.of(dialogue), Set.of(), Set.of("farmer_rescue"));

            // Assert
            assertThat(messages(errors)).containsExactly("'nodes.greeting.choices[1].encounter' must not be blank");
        }

        @ParameterizedTest
        @ValueSource(strings = {"CLOSE", "OPEN_QUESTS", "ACCEPT_QUEST", "next"})
        void rejectsEncounterOnOtherChoices(String action) {
            // Arrange
            DialogueChoiceConfig choice = action.equals("next")
                    ? nextChoice("Continue", "greeting")
                    : actionChoice("Continue", DialogueAction.valueOf(action));
            if (action.equals("ACCEPT_QUEST")) {
                choice.setQuest("quest");
            }
            choice.setEncounter("farmer_rescue");
            DialogueConfig dialogue = dialogue("farmer_help").startingAt("greeting")
                    .node("greeting", "Help me!", choice).build();

            // Act
            var errors = validate(List.of(dialogue), Set.of("quest"), Set.of("farmer_rescue"));

            // Assert
            assertThat(messages(errors)).containsExactly(
                    "'nodes.greeting.choices[1].encounter' is only allowed for START_ENCOUNTER");
        }
    }

    @Nested
    class QuestActions {

        @Test
        void acceptsValidQuestReference() {
            // Arrange
            DialogueConfig dialogue = dialogue("miner_intro")
                    .startingAt("greeting")
                    .node("greeting", "Hello.", acceptQuestChoice("I'll help", QuestId.of("miners_materials")))
                    .build();

            // Act
            List<String> errors = validate(List.of(dialogue), Set.of("miners_materials"));

            // Assert
            assertThat(errors)
                    .as("a quest action should accept a known quest ID")
                    .isEmpty();
        }

        @Test
        void reportsUnknownQuestReference() {
            // Arrange
            DialogueConfig dialogue = dialogue("miner_intro")
                    .startingAt("greeting")
                    .node("greeting", "Hello.", acceptQuestChoice("I'll help", QuestId.of("missing_quest")))
                    .build();

            // Act
            List<String> errors = validate(List.of(dialogue), Set.of("miners_materials"));

            // Assert
            assertThat(messages(errors))
                    .as("an unknown quest ID should identify the invalid choice")
                    .containsExactly("'nodes.greeting.choices[1].quest' does not exist: missing_quest");
        }

        @Test
        void requiresQuestForAcceptAction() {
            // Arrange
            DialogueConfig dialogue = dialogue("miner_intro")
                    .startingAt("greeting")
                    .node("greeting", "Hello.", actionChoice("I'll help", DialogueAction.ACCEPT_QUEST))
                    .build();

            // Act
            List<String> errors = validate(List.of(dialogue), Set.of());

            // Assert
            assertThat(messages(errors))
                    .as("accepting a quest should require a quest ID")
                    .containsExactly("'nodes.greeting.choices[1].quest' is required for ACCEPT_QUEST");
        }

        @Test
        void rejectsQuestOnCloseAction() {
            // Arrange
            DialogueChoiceConfig choice = actionChoice("Goodbye", DialogueAction.CLOSE);
            choice.setQuest("miners_materials");
            DialogueConfig dialogue = dialogue("miner_intro")
                    .startingAt("greeting")
                    .node("greeting", "Hello.", choice)
                    .build();

            // Act
            List<String> errors = validate(List.of(dialogue), Set.of("miners_materials"));

            // Assert
            assertThat(messages(errors))
                    .as("a close action should not carry a quest ID")
                    .containsExactly("'nodes.greeting.choices[1].quest' is only allowed for ACCEPT_QUEST");
        }
    }

    @Nested
    class Structure {

        @Test
        void acceptsValidBranchAndActions() {
            // Arrange
            DialogueConfig dialogue = dialogue("miner_intro")
                    .startingAt("greeting")
                    .node("greeting", "Hello.", nextChoice("Continue", "details"))
                    .node("details", "More information.", actionChoice("Finish", DialogueAction.CLOSE))
                    .build();

            // Act
            List<String> errors = validate(List.of(dialogue), Set.of());

            // Assert
            assertThat(errors)
                    .as("valid node links and actions should pass validation")
                    .isEmpty();
        }

        @Test
        void reportsBlankIdentityMissingStartAndEmptyNodes() {
            // Arrange
            DialogueConfig dialogue = dialogue(" ").startingAt(" ").build();

            // Act
            List<String> errors = validate(List.of(dialogue), Set.of());

            // Assert
            assertThat(messages(errors))
                    .as("all missing top-level fields should be reported")
                    .contains("'id' must not be blank", "'start' must not be blank", "'nodes' must not be empty");
        }

        @Test
        void reportsDuplicateIdsAndUnknownStart() {
            // Arrange
            DialogueConfig first = validDialogue("miner_intro").startingAt("missing").build();
            DialogueConfig second = validDialogue("miner_intro").build();

            // Act
            List<String> errors = validate(List.of(first, second), Set.of());

            // Assert
            assertThat(messages(errors))
                    .as("duplicate IDs and broken start links should be reported")
                    .contains("'id' is used by more than one dialogue", "'start' is no node of this dialogue: missing");
        }

        @Test
        void reportsInvalidNodeAndChoiceFields() {
            // Arrange
            DialogueConfig dialogue = dialogue("miner_intro")
                    .startingAt("greeting")
                    .node("greeting", " ", nextChoice(" ", "missing"), nextChoice("Neither", null))
                    .node(" ", "Unused")
                    .build();

            // Act
            List<String> errors = validate(List.of(dialogue), Set.of());

            // Assert
            assertThat(messages(errors))
                    .as("invalid node and choice fields should all be reported")
                    .contains("'nodes' must not have a blank key", "'nodes.greeting.text' must not be blank",
                            "'nodes.greeting.choices[1].text' must not be blank",
                            "'nodes.greeting.choices[1].next' is no node of this dialogue: missing",
                            "'nodes.greeting.choices[2]' needs exactly one of next or action");
        }

        @Test
        void rejectsChoiceWithBothOutcomes() {
            // Arrange
            DialogueChoiceConfig choice = nextChoice("Continue", "greeting");
            choice.setAction(DialogueAction.CLOSE.name());
            DialogueConfig dialogue = dialogue("miner_intro")
                    .startingAt("greeting")
                    .node("greeting", "Hello.", choice)
                    .build();

            // Act
            List<String> errors = validate(List.of(dialogue), Set.of());

            // Assert
            assertThat(messages(errors))
                    .as("one answer cannot navigate and perform an action")
                    .contains("'nodes.greeting.choices[1]' needs exactly one of next or action");
        }

        @Test
        void rejectsBlankNextEvenWhenActionExists() {
            // Arrange
            DialogueChoiceConfig choice = actionChoice("Close", DialogueAction.CLOSE);
            choice.setNext(" ");
            DialogueConfig dialogue = dialogue("miner_intro")
                    .startingAt("greeting")
                    .node("greeting", "Hello.", choice)
                    .build();

            // Act
            List<String> errors = validate(List.of(dialogue), Set.of());

            // Assert
            assertThat(messages(errors))
                    .as("a blank next field should not be hidden by an action")
                    .contains("'nodes.greeting.choices[1].next' must not be blank");
        }

        @Test
        void reportsNullEntriesWithoutThrowing() {
            // Arrange
            DialogueConfig dialogue = dialogue("miner_intro")
                    .startingAt("greeting")
                    .node("greeting", "Hello.", (DialogueChoiceConfig) null)
                    .node("broken", (DialogueNodeConfig) null)
                    .build();

            // Act
            List<String> errors = validate(
                    List.of(dialogue), Set.of());

            // Assert
            assertThat(messages(errors))
                    .as("null YAML entries should produce validation errors")
                    .contains("'nodes.broken' must not be empty", "'nodes.greeting.choices[1]' must not be empty");
        }
    }

    @Nested
    class Actions {

        @Test
        void rejectsUnknownActionWithChoiceLocation() {
            // Arrange
            DialogueChoiceConfig choice = actionChoice("Teleport", DialogueAction.CLOSE);
            choice.setAction("TELEPORT");
            DialogueConfig dialogue = dialogue("miner_intro")
                    .startingAt("greeting")
                    .node("greeting", "Hello.", choice)
                    .build();

            // Act
            List<String> errors = validate(List.of(dialogue), Set.of());

            // Assert
            assertThat(messages(errors))
                    .as("an unknown action should be reported at the affected choice")
                    .containsExactly("'nodes.greeting.choices[1].action' is unknown: TELEPORT " + valid(DialogueAction.values()));
        }

        @Test
        void rejectsBlankActionWithChoiceLocation() {
            // Arrange
            DialogueChoiceConfig choice = actionChoice("Leave", DialogueAction.CLOSE);
            choice.setAction(" ");
            DialogueConfig dialogue = dialogue("miner_intro")
                    .startingAt("greeting")
                    .node("greeting", "Hello.", choice)
                    .build();

            // Act
            List<String> errors = validate(List.of(dialogue), Set.of());

            // Assert
            assertThat(messages(errors))
                    .as("a present but blank action should not pass as a valid outcome")
                    .containsExactly("'nodes.greeting.choices[1].action' must not be blank");
        }
    }

    @Nested
    class Conditions {

        @Test
        void acceptsTopLevelAndChoiceConditions() {
            // Arrange
            DialogueChoiceConfig choice = actionChoice("Help", DialogueAction.CLOSE);
            choice.setCondition(condition(List.of(questStatus("miners_materials", "LOCKED")),
                    List.of(skillLevel("COMBAT", 3))));
            DialogueConfig dialogue = dialogue("miner_intro")
                    .startingAt("greeting")
                    .node("greeting", "Hello.", choice)
                    .build();
            dialogue.setCondition(condition(List.of(questStatus("earlier_quest", "COMPLETED")), List.of()));

            // Act
            List<String> errors = validate(List.of(dialogue),
                    Set.of("miners_materials", "earlier_quest"));

            // Assert
            assertThat(errors)
                    .as("known quests, statuses and skills should be valid at both condition levels")
                    .isEmpty();
        }

        @Test
        void acceptsAListOfQuestStatusesAndRejectsInvalidLists() {
            // Arrange
            QuestStatusDefinitionConfig anyOpen = questStatus("miners_materials", null);
            anyOpen.setStatuses(List.of("LOCKED", "UNLOCKED"));
            QuestStatusDefinitionConfig both = questStatus("miners_materials", "LOCKED");
            both.setStatuses(List.of("UNLOCKED"));
            QuestStatusDefinitionConfig empty = questStatus("earlier_quest", null);
            empty.setStatuses(List.of());
            QuestStatusDefinitionConfig unknown = questStatus("third_quest", null);
            unknown.setStatuses(List.of("LOCKED", "FINISHED"));
            DialogueConfig valid = validDialogue("valid").build();
            valid.setCondition(condition(List.of(anyOpen), List.of()));
            DialogueConfig invalid = validDialogue("invalid").build();
            invalid.setCondition(condition(List.of(both, empty, unknown), List.of()));
            Set<String> quests = Set.of("miners_materials", "earlier_quest", "third_quest");

            // Act
            var validErrors = validate(List.of(valid), quests);
            var invalidErrors = validate(List.of(invalid), quests);

            // Assert
            assertThat(validErrors).isEmpty();
            assertThat(messages(invalidErrors)).containsExactly(
                    "'condition.quests[1]' must not have both status and statuses",
                    "'condition.quests[2].statuses' must not be empty",
                    "'condition.quests[3].statuses[2]' is unknown: FINISHED " + valid(QuestStatus.values()));
        }

        @Test
        void identifiesInvalidTopLevelConditionFields() {
            // Arrange
            DialogueConfig dialogue = validDialogue("miner_intro").build();
            dialogue.setCondition(condition(List.of(questStatus("missing_quest", "FINISHED")),
                    List.of(skillLevel("MAGIC", 0))));

            // Act
            List<String> errors = validate(List.of(dialogue), Set.of());

            // Assert
            assertThat(messages(errors))
                    .as("invalid dialogue conditions should identify their field and value")
                    .containsExactly(
                            "'condition.quests[1].id' does not exist: missing_quest",
                            "'condition.quests[1].status' is unknown: FINISHED " + valid(QuestStatus.values()),
                            "'condition.skills[1].type' is unknown: MAGIC " + valid(SkillType.values()),
                            "'condition.skills[1].level' must be positive, was 0");
        }

        @Test
        void identifiesInvalidChoiceConditionFields() {
            // Arrange
            DialogueChoiceConfig choice = actionChoice("Help", DialogueAction.CLOSE);
            choice.setCondition(condition(List.of(questStatus(" ", " ")),
                    List.of(skillLevel("", -1))));
            DialogueConfig dialogue = dialogue("miner_intro")
                    .startingAt("greeting")
                    .node("greeting", "Hello.", choice)
                    .build();

            // Act
            List<String> errors = validate(List.of(dialogue), Set.of());

            // Assert
            assertThat(messages(errors))
                    .as("a choice condition should report missing fields with its node and choice index")
                    .containsExactly(
                            "'nodes.greeting.choices[1].condition.quests[1].id' must not be blank",
                            "'nodes.greeting.choices[1].condition.quests[1].status' must not be blank",
                            "'nodes.greeting.choices[1].condition.skills[1].type' must not be blank",
                            "'nodes.greeting.choices[1].condition.skills[1].level' must be positive, was -1");
        }

        @Test
        void rejectsEmptyDuplicateAndNullConditions() {
            // Arrange
            DialogueChoiceConfig choice = actionChoice("Help", DialogueAction.CLOSE);
            choice.setCondition(new DialogueConditionConfig());
            DialogueConfig dialogue = dialogue("miner_intro")
                    .startingAt("greeting")
                    .node("greeting", "Hello.", choice)
                    .build();
            dialogue.setCondition(condition(
                    Arrays.asList(questStatus("miners_materials", "LOCKED"),
                            questStatus("miners_materials", "ACTIVE"), null),
                    Arrays.asList(skillLevel("COMBAT", 3), skillLevel("COMBAT", 5), null)));

            // Act
            List<String> errors = validate(List.of(dialogue),
                    Set.of("miners_materials"));

            // Assert
            assertThat(messages(errors))
                    .as("duplicate, null and empty condition definitions should be rejected before mapping")
                    .containsExactly(
                            "'condition.quests[2].id' is used more than once: miners_materials",
                            "'condition.quests[3]' must not be empty",
                            "'condition.skills[2].type' is used more than once: COMBAT",
                            "'condition.skills[3]' must not be empty",
                            "'nodes.greeting.choices[1].condition' needs at least one quest, skill or encounter");
        }
    }

    @Nested
    class EncounterConditions {

        @ParameterizedTest
        @EnumSource(EncounterStatus.class)
        void acceptsEncounterOnlyConditionsAtBothLevels(EncounterStatus status) {
            // Arrange
            DialogueConfig dialogue = validDialogue("farmer_help").build();
            dialogue.setCondition(encounterCondition(encounterStatus("farmer_rescue", status.name())));
            dialogue.getNodes().get("greeting").getChoices().getFirst()
                    .setCondition(encounterCondition(encounterStatus("farmer_rescue", status.name())));

            // Act
            var errors = validate(List.of(dialogue), Set.of(), Set.of("farmer_rescue"));

            // Assert
            assertThat(errors).isEmpty();
        }

        @Test
        void reportsUnknownEncounterAndStatusAtBothLevels() {
            // Arrange
            DialogueConfig dialogue = validDialogue("farmer_help").build();
            dialogue.setCondition(encounterCondition(encounterStatus("missing", "RUNNING")));
            dialogue.getNodes().get("greeting").getChoices().getFirst()
                    .setCondition(encounterCondition(encounterStatus("other_missing", "ACTIVE")));

            // Act
            var errors = validate(List.of(dialogue), Set.of(), Set.of("farmer_rescue"));

            // Assert
            assertThat(errors).allSatisfy(error -> assertThat(error).startsWith("farmer_help: "));
            assertThat(messages(errors)).containsExactly(
                    "'condition.encounters[1].id' does not exist: missing",
                    "'condition.encounters[1].status' is unknown: RUNNING " + valid(EncounterStatus.values()),
                    "'nodes.greeting.choices[1].condition.encounters[1].id' does not exist: other_missing",
                    "'nodes.greeting.choices[1].condition.encounters[1].status' is unknown: ACTIVE " + valid(EncounterStatus.values()));
        }

        @ParameterizedTest
        @ValueSource(strings = {"", " ", "\t\n"})
        void rejectsBlankEncounterFields(String value) {
            // Arrange
            DialogueConfig dialogue = validDialogue("farmer_help").build();
            dialogue.setCondition(encounterCondition(encounterStatus(value, value)));

            // Act
            var errors = validate(List.of(dialogue), Set.of(), Set.of("farmer_rescue"));

            // Assert
            assertThat(messages(errors)).containsExactly(
                    "'condition.encounters[1].id' must not be blank",
                    "'condition.encounters[1].status' must not be blank");
        }

        @Test
        void rejectsNullDuplicateAndIncompleteEncounterEntries() {
            // Arrange
            DialogueConfig dialogue = validDialogue("farmer_help").build();
            dialogue.setCondition(encounterCondition(
                    encounterStatus("farmer_rescue", "FAILED"),
                    encounterStatus("farmer_rescue", "COMPLETED"),
                    null, encounterStatus(null, null)));

            // Act
            var errors = validate(List.of(dialogue), Set.of(), Set.of("farmer_rescue"));

            // Assert
            assertThat(messages(errors)).containsExactly(
                    "'condition.encounters[2].id' is used more than once: farmer_rescue",
                    "'condition.encounters[3]' must not be empty",
                    "'condition.encounters[4].id' must not be blank",
                    "'condition.encounters[4].status' must not be blank");
        }

        @Test
        void rejectsAnExplicitlyEmptyEncounterCondition() {
            // Arrange
            DialogueConfig dialogue = validDialogue("farmer_help").build();
            dialogue.setCondition(encounterCondition());

            // Act
            var errors = validate(List.of(dialogue), Set.of(), Set.of("farmer_rescue"));

            // Assert
            assertThat(messages(errors)).containsExactly(
                    "'condition' needs at least one quest, skill or encounter");
        }
    }

    private DialogueConditionConfig encounterCondition(EncounterStatusDefinitionConfig... encounters) {
        DialogueConditionConfig config = new DialogueConditionConfig();
        config.setEncounters(Arrays.asList(encounters));
        return config;
    }

    private EncounterStatusDefinitionConfig encounterStatus(String id, String status) {
        EncounterStatusDefinitionConfig config = new EncounterStatusDefinitionConfig();
        config.setId(id);
        config.setStatus(status);
        return config;
    }

    private DialogueConditionConfig condition(List<QuestStatusDefinitionConfig> quests,
                                              List<SkillStatusDefinitionConfig> skills) {
        DialogueConditionConfig config = new DialogueConditionConfig();
        config.setQuests(quests);
        config.setSkills(skills);
        return config;
    }

    private QuestStatusDefinitionConfig questStatus(String id, String status) {
        QuestStatusDefinitionConfig config = new QuestStatusDefinitionConfig();
        config.setId(id);
        config.setStatus(status);
        return config;
    }

    private SkillStatusDefinitionConfig skillLevel(String type, int level) {
        SkillStatusDefinitionConfig config = new SkillStatusDefinitionConfig();
        config.setType(type);
        config.setLevel(level);
        return config;
    }

    private List<String> validate(List<DialogueConfig> dialogues, Set<String> quests) {
        return validate(dialogues, quests, Set.of());
    }

    private List<String> validate(List<DialogueConfig> dialogues, Set<String> quests, Set<String> encounters) {
        return validator.validateAll(dialogues, quests, encounters).lines();
    }

    /** The problems without the dialogue they belong to. */
    private static List<String> messages(List<String> errors) {
        return errors.stream().map(error -> error.substring(error.indexOf(": ") + 2)).toList();
    }

    private static String valid(Object[] constants) {
        return "(valid: " + Arrays.toString(constants) + ")";
    }
}
