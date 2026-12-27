package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.parser;

import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestDefinitions;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueChoice;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.ConditionContext;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.EncounterCondition;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueAction;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueChoiceConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueConfig;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.DefinitionParseException;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.mapper.DialogueMapper;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillSnapshot;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class DialogueParserTest {

    private final DialogueMapper mapper = new DialogueMapper(InMemoryQuestDefinitions.catalogOf(List.of()));
    private final DialogueParser parser = new DialogueParserYamlImpl();

    @Nested
    class Mapping {

        @Test
        void mapsEncounterActionAndRetainsChoiceOrderWithoutAQuest() {
            // Arrange
            InputStream input = yaml("""
                    id: farmer_help
                    start: greeting
                    nodes:
                      greeting:
                        text: Goblins are coming. Will you help?
                        choices:
                          - text: I'll help.
                            action: START_ENCOUNTER
                            encounter: farmer_rescue
                          - text: Not now.
                            action: CLOSE
                    """);

            // Act
            DialogueConfig config = parser.parse(input);
            var choices = mapper.apply(config).nodes().get("greeting").choices();

            // Assert
            assertThat(choices).extracting(DialogueChoice::text).containsExactly("I'll help.", "Not now.");
            assertThat(choices.getFirst().action()).isEqualTo(DialogueAction.START_ENCOUNTER);
            assertThat(choices.getFirst().encounter()).isEqualTo(EncounterId.of("farmer_rescue"));
            assertThat(choices.getFirst().quest()).isNull();
            assertThat(choices.getLast().encounter()).isNull();
        }

        @Test
        void mapsMultipleConditionsAndRequiresAllOfThem() {
            // Arrange
            InputStream dialogueYaml = yaml("""
                    id: miner_intro
                    start: greeting
                    nodes:
                      greeting:
                        text: "Can you help?"
                        choices:
                          - text: "I'll help."
                            action: CLOSE
                            condition:
                              quests:
                                - id: miners_materials
                                  status: LOCKED
                                - id: earlier_quest
                                  status: COMPLETED
                              skills:
                                - type: COMBAT
                                  level: 3
                          - text: "Not now."
                            action: CLOSE
                    """);
            ConditionContext eligible = new ConditionContext(
                    Map.of(QuestId.of("earlier_quest"), QuestStatus.COMPLETED),
                    List.of(new SkillSnapshot(3, 0, SkillType.COMBAT)),
                    Map.of());
            ConditionContext insufficientSkill = new ConditionContext(
                    Map.of(QuestId.of("earlier_quest"), QuestStatus.COMPLETED),
                    List.of(new SkillSnapshot(2, 0, SkillType.COMBAT)),
                    Map.of());
            ConditionContext wrongQuestStatus = new ConditionContext(
                    Map.of(QuestId.of("earlier_quest"), QuestStatus.ACTIVE),
                    List.of(new SkillSnapshot(3, 0, SkillType.COMBAT)),
                    Map.of());

            // Act
            DialogueConfig config = parser.parse(dialogueYaml);
            var choices = mapper.apply(config).nodes().get("greeting").choices();
            DialogueChoice conditional = choices.getFirst();

            // Assert
            assertThat(conditional.conditions())
                    .as("both quest requirements and the skill requirement should be mapped")
                    .hasSize(3);
            assertThat(conditional.isAvailable(eligible))
                    .as("an absent quest status should count as LOCKED and all requirements should pass")
                    .isTrue();
            assertThat(conditional.isAvailable(insufficientSkill))
                    .as("a skill below the required level should hide the choice")
                    .isFalse();
            assertThat(conditional.isAvailable(wrongQuestStatus))
                    .as("a mismatched quest status should hide the choice")
                    .isFalse();
            assertThat(choices.get(1).isAvailable(insufficientSkill))
                    .as("a choice without conditions should remain available")
                    .isTrue();
        }

        @Test
        void mapsNamedNodesAndBothChoiceOutcomes() {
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
                    .isEqualTo(DialogueAction.OPEN_QUESTS.name());
            assertThat(dialogue.getNodes().get("greeting").getChoices().get(2).getAction())
                    .as("exit choice should map to CLOSE")
                    .isEqualTo(DialogueAction.CLOSE.name());
            assertThat(dialogue.getNodes().get("explanation").getChoices())
                    .as("an explicitly empty choice list should stay empty")
                    .isEmpty();
        }

        @Test
        void retainsDefaultsForOmittedCollections() {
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
        void readsAListOfAcceptedQuestStatuses() {
            // Arrange
            InputStream dialogueYaml = yaml("""
                    id: welcome
                    start: greeting
                    condition:
                      quests:
                        - id: harvest
                          statuses: ["LOCKED", "UNLOCKED"]
                    nodes:
                      greeting:
                        text: "Hello."
                        choices:
                          - text: "Bye"
                            action: CLOSE
                    """);

            // Act
            DialogueConfig config = parser.parse(dialogueYaml);

            // Assert
            var quest = config.getCondition().getQuests().getFirst();
            assertThat(quest.getStatus()).isNull();
            assertThat(quest.acceptedStatuses()).containsExactly("LOCKED", "UNLOCKED");
        }

        @ParameterizedTest
        @EnumSource(EncounterStatus.class)
        void mapsEncounterConditionsAtDialogueAndChoiceLevel(EncounterStatus status) {
            // Arrange
            InputStream input = yaml("""
                    id: farmer_help
                    start: greeting
                    condition:
                      encounters:
                        - id: farmer_rescue
                          status: %s
                    nodes:
                      greeting:
                        text: Will you help?
                        choices:
                          - text: Yes.
                            action: START_ENCOUNTER
                            encounter: farmer_rescue
                            condition:
                              encounters:
                                - id: farmer_rescue
                                  status: %s
                              quests:
                                - id: invitation
                                  status: COMPLETED
                              skills:
                                - type: COMBAT
                                  level: 3
                    """.formatted(status, status));

            // Act
            DialogueConfig config = parser.parse(input);
            var dialogue = mapper.apply(config);
            var choice = dialogue.nodes().get("greeting").choices().getFirst();

            // Assert
            assertThat(config.getCondition().getEncounters().getFirst().getStatus())
                    .isEqualTo(status.name());
            assertThat(dialogue.conditions()).containsExactly(
                    new EncounterCondition(EncounterId.of("farmer_rescue"), status));
            assertThat(choice.conditions()).hasSize(3)
                    .contains(new EncounterCondition(EncounterId.of("farmer_rescue"), status));
            assertThat(choice.isAvailable(new ConditionContext(
                    Map.of(QuestId.of("invitation"), QuestStatus.COMPLETED),
                    List.of(new SkillSnapshot(3, 0, SkillType.COMBAT)),
                    Map.of(EncounterId.of("farmer_rescue"), status)))).isTrue();
            assertThat(choice.isAvailable(new ConditionContext(
                    Map.of(QuestId.of("invitation"), QuestStatus.COMPLETED),
                    List.of(new SkillSnapshot(3, 0, SkillType.COMBAT)), Map.of()))).isFalse();
        }
    }

    @Nested
    class Errors {

        @Test
        void throwsDialogueParseExceptionWhenYamlIsMalformed() {
            // Arrange
            InputStream malformedYaml = yaml("id: [invalid");

            // Act
            Throwable thrown = catchThrowable(() -> parser.parse(malformedYaml));

            // Assert
            assertThat(thrown)
                    .as("malformed YAML should be reported as a dialogue parse error")
                    .isInstanceOf(DefinitionParseException.class);
        }

        @Test
        void rejectsDuplicateNodeKeysBeforeValidation() {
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
                    .isInstanceOf(DefinitionParseException.class);
        }
    }

    @Nested
    class PreserveForValidation {

        @Test
        void preservesIncompleteInputForLaterValidation() {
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
        void preservesUnknownActionForValidation() {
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
            DialogueConfig config = parser.parse(dialogueYaml);

            // Assert
            assertThat(config.getNodes().get("greeting").getChoices().getFirst().getAction())
                    .as("unknown actions should remain available for a precise validation error")
                    .isEqualTo("TELEPORT");
        }

        @Test
        void preservesUnknownConditionValuesForValidation() {
            // Arrange
            InputStream dialogueYaml = yaml("""
                    id: miner_intro
                    start: greeting
                    condition:
                      quests:
                        - id: miners_materials
                          status: FINISHED
                    nodes:
                      greeting:
                        text: "Hello."
                        choices:
                          - text: "Help"
                            action: CLOSE
                            condition:
                              skills:
                                - type: MAGIC
                                  level: 3
                    """);

            // Act
            DialogueConfig config = parser.parse(dialogueYaml);

            // Assert
            assertThat(config.getCondition().getQuests().getFirst().getStatus())
                    .as("an unknown quest status should reach validation as its original YAML value")
                    .isEqualTo("FINISHED");
            assertThat(config.getNodes().get("greeting").getChoices().getFirst()
                    .getCondition().getSkills().getFirst().getType())
                    .as("an unknown skill type should reach validation as its original YAML value")
                    .isEqualTo("MAGIC");
        }

        @Test
        void retainsUnknownEncounterStatusForValidation() {
            // Arrange
            InputStream input = yaml("""
                    id: farmer_help
                    start: greeting
                    condition:
                      encounters:
                        - id: farmer_rescue
                          status: RUNNING
                    nodes:
                      greeting:
                        text: Hello.
                    """);

            // Act
            DialogueConfig config = parser.parse(input);

            // Assert
            assertThat(config.getCondition().getEncounters().getFirst().getStatus())
                    .isEqualTo("RUNNING");
        }
    }

    private InputStream yaml(String content) {
        return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
    }
}
