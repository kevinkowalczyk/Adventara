package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.registry;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.InvalidDefinitionException;
import static io.github.kevinkowalczyk.adventara.dialogue.DialogueConfigBuilder.dialogue;
import static io.github.kevinkowalczyk.adventara.dialogue.DialogueConfigBuilder.startEncounterChoice;
import static io.github.kevinkowalczyk.adventara.dialogue.DialogueConfigBuilder.validDialogue;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.dialogue.domain.exception.DialogueException;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.Dialogue;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueId;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.EncounterCondition;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueAction;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueConditionConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.SkillStatusDefinitionConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.loader.DialogueLoader;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.mapper.DialogueMapper;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.parser.DialogueParserYamlImpl;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.DialogueValidator;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules.DialogueConditionsRule;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules.DialogueEncountersRule;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules.DialogueIdentityRule;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules.DialogueNodesRule;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class DialogueRegistryTest {

    private static final List<String> RESOURCE_NAMES = List.of("miner.yml");
    private final DialogueParserYamlImpl parser = new DialogueParserYamlImpl();
    private final DialogueLoader loader = mock(DialogueLoader.class);
    private final EncounterCatalogQuery encounterRegistry = mock(EncounterCatalogQuery.class);
    private final QuestCatalogQuery questService = mock(QuestCatalogQuery.class);

    private final DialogueRegistry registry = new DialogueRegistry(
            loader,
            new DialogueValidator(List.of(new DialogueIdentityRule(), new DialogueNodesRule(),
                    new DialogueConditionsRule(), new DialogueEncountersRule())),
            new DialogueMapper(questService),
            RESOURCE_NAMES,
            questService,
            encounterRegistry
    );

    @Nested
    class LoadValidatedDialogues {

        @Test
        void resolvesEncounterIdsFromTheCatalogue() throws IOException {
            // Arrange
            DialogueConfig config = dialogue("farmer_help").startingAt("greeting")
                    .node("greeting", "Help me!", startEncounterChoice("Yes", "farmer_rescue"))
                    .build();
            when(loader.loadAll(RESOURCE_NAMES)).thenReturn(List.of(config));
            when(encounterRegistry.encounterIds()).thenReturn(java.util.Set.of(EncounterId.of("farmer_rescue")));

            // Act
            List<Dialogue> dialogues = registry.loadValidatedDialogues();

            // Assert
            assertThat(dialogues.getFirst().nodes().get("greeting").choices().getFirst().encounter())
                    .isEqualTo(EncounterId.of("farmer_rescue"));
        }

        @Test
        void rejectsUnknownEncounterBeforeMapping() throws IOException {
            // Arrange
            DialogueConfig config = dialogue("farmer_help").startingAt("greeting")
                    .node("greeting", "Help me!", startEncounterChoice("Yes", "missing_encounter"))
                    .build();
            when(loader.loadAll(RESOURCE_NAMES)).thenReturn(List.of(config));

            // Act
            Throwable thrown = catchThrowable(registry::loadValidatedDialogues);

            // Assert
            assertThat(thrown).isInstanceOf(InvalidDefinitionException.class)
                    .hasMessageContaining("'nodes.greeting.choices[1].encounter' does not exist: missing_encounter");
        }

        @Test
        void validatesAndMapsParsedEncounterConditions() throws IOException {
            // Arrange
            String yaml = """
                    id: farmer_help
                    start: greeting
                    condition:
                      encounters:
                        - id: farmer_rescue
                          status: COMPLETED
                    nodes:
                      greeting:
                        text: Thank you.
                        choices:
                          - text: Goodbye.
                            action: CLOSE
                            condition:
                              encounters:
                                - id: farmer_rescue
                                  status: COMPLETED
                    """;
            DialogueConfig config = parser.parse(
                    new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)));
            when(loader.loadAll(RESOURCE_NAMES)).thenReturn(List.of(config));
            when(encounterRegistry.encounterIds()).thenReturn(java.util.Set.of(EncounterId.of("farmer_rescue")));

            // Act
            var dialogues = registry.loadValidatedDialogues();

            // Assert
            assertThat(dialogues.getFirst().conditions()).containsExactly(
                    new EncounterCondition(EncounterId.of("farmer_rescue"), EncounterStatus.COMPLETED));
            assertThat(dialogues.getFirst().nodes().get("greeting").choices().getFirst().conditions())
                    .containsExactly(new EncounterCondition(EncounterId.of("farmer_rescue"), EncounterStatus.COMPLETED));
        }

        @ParameterizedTest
        @ValueSource(strings = {"COMPLETED", "RUNNING"})
        void rejectsParsedUnknownEncounterConditionBeforeMapping(String status) throws IOException {
            // Arrange
            String yaml = """
                    id: farmer_help
                    start: greeting
                    condition:
                      encounters:
                        - id: missing
                          status: %s
                    nodes:
                      greeting:
                        text: Hello.
                    """.formatted(status);
            DialogueConfig config = parser.parse(
                    new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)));
            when(loader.loadAll(RESOURCE_NAMES)).thenReturn(List.of(config));

            // Act
            Throwable thrown = catchThrowable(registry::loadValidatedDialogues);

            // Assert
            assertThat(thrown).isInstanceOf(InvalidDefinitionException.class)
                    .hasMessageContaining("'condition.encounters[1].id' does not exist: missing");
            if (status.equals("RUNNING")) {
                assertThat(thrown).hasMessageContaining("'condition.encounters[1].status' is unknown: RUNNING");
            }
        }

        @Test
        void mapsValidDefinitions() throws IOException {
            // Arrange
            DialogueConfig config = validDialogue("miner_intro").build();
            when(loader.loadAll(RESOURCE_NAMES)).thenReturn(List.of(config));

            // Act
            List<Dialogue> dialogues = registry.loadValidatedDialogues();

            // Assert
            assertThat(dialogues)
                    .as("one valid config should produce one dialogue")
                    .hasSize(1);

            Dialogue dialogue = dialogues.getFirst();

            assertThat(dialogue.id())
                    .as("the mapped dialogue should preserve its ID")
                    .isEqualTo(DialogueId.of("miner_intro"));
            assertThat(dialogue.start())
                    .as("the mapped dialogue should preserve its start node")
                    .isEqualTo("greeting");
            assertThat(dialogue.nodes().get("greeting").choices().getFirst().action())
                    .as("the mapped choice should preserve its action")
                    .isEqualTo(DialogueAction.OPEN_QUESTS);
        }

        @Test
        void rejectsInvalidDefinitionsBeforeMapping() throws IOException {
            // Arrange
            DialogueConfig config = validDialogue("miner_intro").startingAt("missing").build();
            when(loader.loadAll(RESOURCE_NAMES)).thenReturn(List.of(config));

            // Act
            Throwable thrown = catchThrowable(registry::loadValidatedDialogues);

            // Assert
            assertThat(thrown)
                    .as("invalid dialogue links should stop catalogue construction")
                    .isInstanceOf(InvalidDefinitionException.class)
                    .hasMessageContaining("'start' is no node of this dialogue: missing");
        }

        @Test
        void rejectsUnknownConditionEnumBeforeMapping() throws IOException {
            // Arrange
            SkillStatusDefinitionConfig skill = new SkillStatusDefinitionConfig();
            skill.setType("MAGIC");
            skill.setLevel(3);
            DialogueConditionConfig condition = new DialogueConditionConfig();
            condition.setSkills(List.of(skill));
            DialogueConfig config = validDialogue("miner_intro").build();
            config.setCondition(condition);
            when(loader.loadAll(RESOURCE_NAMES)).thenReturn(List.of(config));

            // Act
            Throwable thrown = catchThrowable(registry::loadValidatedDialogues);

            // Assert
            assertThat(thrown)
                    .as("invalid condition values should produce a validation error before enum mapping")
                    .isInstanceOf(InvalidDefinitionException.class)
                    .hasMessageContaining("'condition.skills[1].type' is unknown: MAGIC");
        }

        @Test
        void wrapsIoFailure() throws IOException {
            // Arrange
            IOException cause = new IOException("read failed");
            when(loader.loadAll(RESOURCE_NAMES)).thenThrow(cause);

            // Act
            Throwable thrown = catchThrowable(registry::loadValidatedDialogues);

            // Assert
            assertThat(thrown)
                    .as("file I/O failures should retain their cause")
                    .isInstanceOf(DialogueException.class)
                    .hasCause(cause);
        }
    }
}
