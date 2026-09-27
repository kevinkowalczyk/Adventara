package de.htwsaar.stl.questplugin.dialogue.domain;

import de.htwsaar.stl.questplugin.dialogue.domain.config.DialogueConfig;
import de.htwsaar.stl.questplugin.dialogue.domain.config.DialogueAction;
import de.htwsaar.stl.questplugin.dialogue.domain.config.DialogueChoiceConfig;
import de.htwsaar.stl.questplugin.dialogue.domain.validator.DialogueValidationResult;
import de.htwsaar.stl.questplugin.dialogue.domain.validator.DialogueValidator;
import de.htwsaar.stl.questplugin.dialogue.domain.validator.DialogueValidatorImpl;
import de.htwsaar.stl.questplugin.dialogue.domain.validator.rules.DialogueIdentityRule;
import de.htwsaar.stl.questplugin.dialogue.domain.validator.rules.DialogueNodesRule;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static de.htwsaar.stl.questplugin.dialogue.DialogueTestData.*;
import static org.assertj.core.api.Assertions.assertThat;

class DialogueValidatorTest {

    private final DialogueValidator validator = new DialogueValidatorImpl(
            List.of(new DialogueIdentityRule(), new DialogueNodesRule()));

    @Test
    void validateAll_ShouldAcceptValidBranchAndActions() {
        // Arrange
        DialogueConfig dialogue = validDialogue("miner_intro");
        dialogue.getNodes().put("greeting", node("Hello.", nextChoice("Continue", "details")));
        dialogue.getNodes().put("details", node("More information.", actionChoice("Finish", DialogueAction.CLOSE)));

        // Act
        List<DialogueValidationResult> errors = validator.validateAll(List.of(dialogue));

        // Assert
        assertThat(errors).as("valid node links and actions should pass validation").isEmpty();
    }

    @Test
    void validateAll_ShouldReportBlankIdentityMissingStartAndEmptyNodes() {
        // Arrange
        DialogueConfig dialogue = validDialogue(" ");
        dialogue.setStart(" ");
        dialogue.getNodes().clear();

        // Act
        List<DialogueValidationResult> errors = validator.validateAll(List.of(dialogue));

        // Assert
        assertThat(messages(errors))
                .as("all missing top-level fields should be reported")
                .contains("id must not be blank", "start must not be blank", "nodes must not be empty");
    }

    @Test
    void validateAll_ShouldReportDuplicateIdsAndUnknownStart() {
        // Arrange
        DialogueConfig first = validDialogue("miner_intro");
        first.setStart("missing");
        DialogueConfig second = validDialogue("miner_intro");

        // Act
        List<DialogueValidationResult> errors = validator.validateAll(List.of(first, second));

        // Assert
        assertThat(messages(errors))
                .as("duplicate IDs and broken start links should be reported")
                .contains("duplicate dialogue id: miner_intro", "start node does not exist: missing");
    }

    @Test
    void validateAll_ShouldReportInvalidNodeAndChoiceFields() {
        // Arrange
        DialogueConfig dialogue = validDialogue("miner_intro");
        dialogue.getNodes().put("greeting", node(" ", nextChoice(" ", "missing"), nextChoice("Neither", null)));
        dialogue.getNodes().put(" ", node("Unused"));

        // Act
        List<DialogueValidationResult> errors = validator.validateAll(List.of(dialogue));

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
        DialogueConfig dialogue = validDialogue("miner_intro");
        var choice = nextChoice("Continue", "greeting");
        choice.setAction(DialogueAction.CLOSE);
        dialogue.getNodes().put("greeting", node("Hello.", choice));

        // Act
        List<DialogueValidationResult> errors = validator.validateAll(List.of(dialogue));

        // Assert
        assertThat(messages(errors))
                .as("one answer cannot navigate and perform an action")
                .contains("node greeting, choice 1: exactly one of next or action is required");
    }

    @Test
    void validateAll_ShouldRejectBlankNextEvenWhenActionExists() {
        // Arrange
        DialogueConfig dialogue = validDialogue("miner_intro");
        var choice = actionChoice("Close", DialogueAction.CLOSE);
        choice.setNext(" ");
        dialogue.getNodes().put("greeting", node("Hello.", choice));

        // Act
        List<DialogueValidationResult> errors = validator.validateAll(List.of(dialogue));

        // Assert
        assertThat(messages(errors))
                .as("a blank next field should not be hidden by an action")
                .contains("node greeting, choice 1: next must not be blank");
    }

    @Test
    void validateAll_ShouldReportNullEntriesWithoutThrowing() {
        // Arrange
        DialogueConfig dialogue = validDialogue("miner_intro");
        dialogue.getNodes().put("broken", null);
        dialogue.getNodes().get("greeting").setChoices(Arrays.asList((DialogueChoiceConfig) null));

        // Act
        List<DialogueValidationResult> errors = validator.validateAll(Arrays.asList(dialogue, null));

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
