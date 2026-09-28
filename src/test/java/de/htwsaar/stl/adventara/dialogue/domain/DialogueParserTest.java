package de.htwsaar.stl.adventara.dialogue.domain;

import de.htwsaar.stl.adventara.dialogue.infrastructure.config.DialogueAction;
import de.htwsaar.stl.adventara.dialogue.infrastructure.config.DialogueChoiceConfig;
import de.htwsaar.stl.adventara.dialogue.infrastructure.config.DialogueConfig;
import de.htwsaar.stl.adventara.dialogue.infrastructure.exception.DialogueParseException;
import de.htwsaar.stl.adventara.dialogue.infrastructure.parser.DialogueParser;
import de.htwsaar.stl.adventara.dialogue.infrastructure.parser.DialogueParserYamlImpl;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

class DialogueParserTest {

    private final DialogueParser parser = new DialogueParserYamlImpl();

    @Test
    void parse_ShouldMapNamedNodesAndBothChoiceOutcomes() {
        // Arrange
        InputStream dialogueYaml = yaml("""
                id: miner_intro
                start: greeting
                nodes:
                  greeting:
                    text: "The mine collapsed. Can you help?"
                    choices:
                      - text: "What happened?"
                        next: explanation
                      - text: "View quests"
                        action: OPEN_QUESTS
                      - text: "Not now"
                        action: CLOSE
                  explanation:
                    text: "Part of the tunnel collapsed."
                    choices: []
                """);

        // Act
        DialogueConfig dialogue = parser.parse(dialogueYaml);

        // Assert
        assertThat(dialogue.getId())
                .as("dialogue ID should come from YAML")
                .isEqualTo("miner_intro");
        assertThat(dialogue.getStart())
                .as("start should retain the node key")
                .isEqualTo("greeting");
        assertThat(dialogue.getNodes())
                .as("arbitrary node names should become map keys")
                .containsOnlyKeys("greeting", "explanation");
        assertThat(dialogue.getNodes().get("greeting").getText())
                .as("greeting should retain its text")
                .isEqualTo("The mine collapsed. Can you help?");
        assertThat(dialogue.getNodes().get("greeting").getChoices())
                .as("choices should retain their YAML order")
                .extracting(DialogueChoiceConfig::getText)
                .containsExactly("What happened?", "View quests", "Not now");
        assertThat(dialogue.getNodes().get("greeting").getChoices().get(0).getNext())
                .as("branch choice should point to its next node")
                .isEqualTo("explanation");
        assertThat(dialogue.getNodes().get("greeting").getChoices().get(1).getAction())
                .as("quest choice should map to OPEN_QUESTS")
                .isEqualTo(DialogueAction.OPEN_QUESTS);
        assertThat(dialogue.getNodes().get("greeting").getChoices().get(2).getAction())
                .as("exit choice should map to CLOSE")
                .isEqualTo(DialogueAction.CLOSE);
        assertThat(dialogue.getNodes().get("explanation").getChoices())
                .as("an explicitly empty choice list should stay empty")
                .isEmpty();
    }

    @Test
    void parse_ShouldRetainDefaultsForOmittedCollections() {
        // Arrange
        InputStream dialogueYaml = yaml("""
                id: short_dialogue
                start: greeting
                nodes:
                  greeting:
                    text: "Hello."
                """);

        // Act
        DialogueConfig dialogue = parser.parse(dialogueYaml);

        // Assert
        assertThat(dialogue.getNodes().get("greeting").getChoices())
                .as("omitted choices should retain the config's empty list")
                .isEmpty();
    }

    @Test
    void parse_ShouldPreserveIncompleteInputForLaterValidation() {
        // Arrange
        InputStream dialogueYaml = yaml("""
                id: incomplete
                nodes:
                  greeting:
                    choices:
                      - text: "Continue"
                """);

        // Act
        DialogueConfig dialogue = parser.parse(dialogueYaml);

        // Assert
        assertThat(dialogue.getStart())
                .as("missing start should be left to validation")
                .isNull();
        assertThat(dialogue.getNodes().get("greeting").getText())
                .as("missing node text should be left to validation")
                .isNull();
        assertThat(dialogue.getNodes().get("greeting").getChoices().getFirst().getNext())
                .as("missing choice outcome should be left to validation")
                .isNull();
    }

    @Test
    void parse_ShouldThrowDialogueParseException_WhenYamlIsMalformed() {
        // Arrange
        InputStream malformedYaml = yaml("id: [invalid");

        // Act
        Throwable thrown = catchThrowable(() -> parser.parse(malformedYaml));

        // Assert
        assertThat(thrown)
                .as("malformed YAML should be reported as a dialogue parse error")
                .isInstanceOf(DialogueParseException.class);
    }

    @Test
    void parse_ShouldThrowDialogueParseException_WhenActionIsUnknown() {
        // Arrange
        InputStream dialogueYaml = yaml("""
                id: invalid_action
                start: greeting
                nodes:
                  greeting:
                    text: "Hello."
                    choices:
                      - text: "Continue"
                        action: TELEPORT
                """);

        // Act
        Throwable thrown = catchThrowable(() -> parser.parse(dialogueYaml));

        // Assert
        assertThat(thrown)
                .as("unknown actions should fail during enum binding")
                .isInstanceOf(DialogueParseException.class);
    }

    @Test
    void parse_ShouldRejectDuplicateNodeKeysBeforeValidation() {
        // Arrange
        InputStream dialogueYaml = yaml("""
                id: duplicate_node
                start: greeting
                nodes:
                  greeting:
                    text: "First version"
                  greeting:
                    text: "Second version"
                """);

        // Act
        Throwable thrown = catchThrowable(() -> parser.parse(dialogueYaml));

        // Assert
        assertThat(thrown)
                .as("duplicate node keys must not silently overwrite earlier dialogue content")
                .isInstanceOf(DialogueParseException.class);
    }

    private InputStream yaml(String content) {
        return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
    }
}
