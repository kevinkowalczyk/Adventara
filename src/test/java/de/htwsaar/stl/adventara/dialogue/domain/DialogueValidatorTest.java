package de.htwsaar.stl.adventara.dialogue.domain;

import de.htwsaar.stl.adventara.dialogue.infrastructure.config.DialogueAction;
import de.htwsaar.stl.adventara.dialogue.infrastructure.config.DialogueChoiceConfig;
import de.htwsaar.stl.adventara.dialogue.infrastructure.config.DialogueConfig;
import de.htwsaar.stl.adventara.dialogue.infrastructure.config.DialogueNodeConfig;
import de.htwsaar.stl.adventara.dialogue.infrastructure.validator.DialogueValidationResult;
import de.htwsaar.stl.adventara.dialogue.infrastructure.validator.DialogueValidator;
import de.htwsaar.stl.adventara.dialogue.infrastructure.validator.DialogueValidatorImpl;
import de.htwsaar.stl.adventara.dialogue.infrastructure.validator.rules.DialogueIdentityRule;
import de.htwsaar.stl.adventara.dialogue.infrastructure.validator.rules.DialogueNodesRule;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static de.htwsaar.stl.adventara.dialogue.DialogueConfigBuilder.*;
import static org.assertj.core.api.Assertions.assertThat;

class DialogueValidatorTest {

    private final DialogueValidator validator =
            new DialogueValidatorImpl(List.of(
                    new DialogueIdentityRule(),
                    new DialogueNodesRule()
            ));

    @Test
    void validateAll_ShouldAcceptValidQuestReference() {
        // Arrange
        DialogueConfig dialogue = dialogue("miner_intro")
                .startingAt("greeting")
                .node("greeting", "Hello.", acceptQuestChoice("I'll help", "miners_materials"))
                .build();

        // Act
        List<DialogueValidationResult> errors = validator.validateAll(List.of(dialogue), Set.of("miners_materials"));

        // Assert
        assertThat(errors)
                .as("a quest action should accept a known quest ID")
                .isEmpty();
    }

    @Test
    void validateAll_ShouldReportUnknownQuestReference() {
        // Arrange
        DialogueConfig dialogue = dialogue("miner_intro")
                .startingAt("greeting")
                .node("greeting", "Hello.", acceptQuestChoice("I'll help", "missing_quest"))
                .build();

        // Act
        List<DialogueValidationResult> errors = validator.validateAll(List.of(dialogue), Set.of("miners_materials"));

        // Assert
        assertThat(messages(errors))
                .as("an unknown quest ID should identify the invalid choice")
                .containsExactly("node greeting, choice 1: quest does not exist: missing_quest");
    }

    @Test
    void validateAll_ShouldRequireQuestForAcceptAction() {
        // Arrange
        DialogueConfig dialogue = dialogue("miner_intro")
                .startingAt("greeting")
                .node("greeting", "Hello.", actionChoice("I'll help", DialogueAction.ACCEPT_QUEST))
                .build();

        // Act
        List<DialogueValidationResult> errors = validator.validateAll(List.of(dialogue), Set.of());

        // Assert
        assertThat(messages(errors))
                .as("accepting a quest should require a quest ID")
                .containsExactly("node greeting, choice 1: quest is required for ACCEPT_QUEST");
    }

    @Test
    void validateAll_ShouldRejectQuestOnCloseAction() {
        // Arrange
        DialogueChoiceConfig choice = actionChoice("Goodbye", DialogueAction.CLOSE);
        choice.setQuest("miners_materials");
        DialogueConfig dialogue = dialogue("miner_intro")
                .startingAt("greeting")
                .node("greeting", "Hello.", choice)
                .build();

        // Act
        List<DialogueValidationResult> errors = validator.validateAll(List.of(dialogue), Set.of("miners_materials"));

        // Assert
        assertThat(messages(errors))
                .as("a close action should not carry a quest ID")
                .containsExactly("node greeting, choice 1: quest is only allowed for ACCEPT_QUEST");
    }

    @Test
    void validateAll_ShouldAcceptValidBranchAndActions() {
        // Arrange
        DialogueConfig dialogue = dialogue("miner_intro")
                .startingAt("greeting")
                .node("greeting", "Hello.", nextChoice("Continue", "details"))
                .node("details", "More information.", actionChoice("Finish", DialogueAction.CLOSE))
                .build();

        // Act
        List<DialogueValidationResult> errors = validator.validateAll(List.of(dialogue), Set.of());

        // Assert
        assertThat(errors)
                .as("valid node links and actions should pass validation")
                .isEmpty();
    }

    @Test
    void validateAll_ShouldReportBlankIdentityMissingStartAndEmptyNodes() {
        // Arrange
        DialogueConfig dialogue = dialogue(" ").startingAt(" ").build();

        // Act
        List<DialogueValidationResult> errors = validator.validateAll(List.of(dialogue), Set.of());

        // Assert
        assertThat(messages(errors))
                .as("all missing top-level fields should be reported")
                .contains("id must not be blank", "start must not be blank", "nodes must not be empty");
    }

    @Test
    void validateAll_ShouldReportDuplicateIdsAndUnknownStart() {
        // Arrange
        DialogueConfig first = validDialogue("miner_intro").startingAt("missing").build();
        DialogueConfig second = validDialogue("miner_intro").build();

        // Act
        List<DialogueValidationResult> errors = validator.validateAll(List.of(first, second), Set.of());

        // Assert
        assertThat(messages(errors))
                .as("duplicate IDs and broken start links should be reported")
                .contains("duplicate dialogue id: miner_intro", "start node does not exist: missing");
    }

    @Test
    void validateAll_ShouldReportInvalidNodeAndChoiceFields() {
        // Arrange
        DialogueConfig dialogue = dialogue("miner_intro")
                .startingAt("greeting")
                .node("greeting", " ", nextChoice(" ", "missing"), nextChoice("Neither", null))
                .node(" ", "Unused")
                .build();

        // Act
        List<DialogueValidationResult> errors = validator.validateAll(List.of(dialogue), Set.of());

        // Assert
        assertThat(messages(errors))
                .as("invalid node and choice fields should all be reported")
                .contains("node key must not be blank", "node greeting: text must not be blank",
                        "node greeting, choice 1: text must not be blank",
                        "node greeting, choice 1: next node does not exist: missing",
                        "node greeting, choice 2: exactly one of next or action is required");
    }

    @Test
    void validateAll_ShouldRejectChoiceWithBothOutcomes() {
        // Arrange
        DialogueChoiceConfig choice = nextChoice("Continue", "greeting");
        choice.setAction(DialogueAction.CLOSE);
        DialogueConfig dialogue = dialogue("miner_intro")
                .startingAt("greeting")
                .node("greeting", "Hello.", choice)
                .build();

        // Act
        List<DialogueValidationResult> errors = validator.validateAll(List.of(dialogue), Set.of());

        // Assert
        assertThat(messages(errors))
                .as("one answer cannot navigate and perform an action")
                .contains("node greeting, choice 1: exactly one of next or action is required");
    }

    @Test
    void validateAll_ShouldRejectBlankNextEvenWhenActionExists() {
        // Arrange
        DialogueChoiceConfig choice = actionChoice("Close", DialogueAction.CLOSE);
        choice.setNext(" ");
        DialogueConfig dialogue = dialogue("miner_intro")
                .startingAt("greeting")
                .node("greeting", "Hello.", choice)
                .build();

        // Act
        List<DialogueValidationResult> errors = validator.validateAll(List.of(dialogue), Set.of());

        // Assert
        assertThat(messages(errors))
                .as("a blank next field should not be hidden by an action")
                .contains("node greeting, choice 1: next must not be blank");
    }

    @Test
    void validateAll_ShouldReportNullEntriesWithoutThrowing() {
        // Arrange
        DialogueConfig dialogue = dialogue("miner_intro")
                .startingAt("greeting")
                .node("greeting", "Hello.", (DialogueChoiceConfig) null)
                .node("broken", (DialogueNodeConfig) null)
                .build();

        // Act
        List<DialogueValidationResult> errors = validator.validateAll(
                java.util.Arrays.asList(dialogue, null), Set.of());

        // Assert
        assertThat(messages(errors))
                .as("null YAML entries should produce validation errors")
                .contains("node broken: definition must not be null", "node greeting, choice 1: definition must not be null",
                        "dialogue definition must not be null");
    }

    private List<String> messages(List<DialogueValidationResult> errors) {
        return errors.stream().map(DialogueValidationResult::message).toList();
    }
}
