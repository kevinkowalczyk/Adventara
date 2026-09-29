package de.htwsaar.stl.adventara.dialogue.domain;

import de.htwsaar.stl.adventara.dialogue.domain.exception.DialogueException;
import de.htwsaar.stl.adventara.dialogue.domain.model.Dialogue;
import de.htwsaar.stl.adventara.dialogue.infrastructure.config.DialogueAction;
import de.htwsaar.stl.adventara.dialogue.infrastructure.config.DialogueConfig;
import de.htwsaar.stl.adventara.dialogue.infrastructure.config.DialogueConditionConfig;
import de.htwsaar.stl.adventara.dialogue.infrastructure.config.SkillStatusDefinitionConfig;
import de.htwsaar.stl.adventara.dialogue.infrastructure.loader.DialogueLoader;
import de.htwsaar.stl.adventara.dialogue.infrastructure.mapper.DialogueMapper;
import de.htwsaar.stl.adventara.dialogue.infrastructure.registry.DialogueRegistry;
import de.htwsaar.stl.adventara.dialogue.infrastructure.validator.DialogueValidatorImpl;
import de.htwsaar.stl.adventara.dialogue.infrastructure.validator.rules.DialogueIdentityRule;
import de.htwsaar.stl.adventara.dialogue.infrastructure.validator.rules.DialogueNodesRule;
import de.htwsaar.stl.adventara.dialogue.infrastructure.validator.rules.DialogueConditionsRule;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static de.htwsaar.stl.adventara.dialogue.DialogueConfigBuilder.validDialogue;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DialogueRegistryTest {

    private static final List<String> RESOURCE_NAMES = List.of("miner.yml");
    private final DialogueLoader loader = mock(DialogueLoader.class);
    private final QuestService questService = mock(QuestService.class);

    private final DialogueRegistry registry = new DialogueRegistry(
            loader,
            new DialogueValidatorImpl(List.of(new DialogueIdentityRule(), new DialogueNodesRule(),
                    new DialogueConditionsRule())),
            new DialogueMapper(),
            RESOURCE_NAMES,
            questService
    );

    @Test
    void loadValidatedDialogues_ShouldMapValidDefinitions() throws IOException {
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
                .isEqualTo("miner_intro");
        assertThat(dialogue.start())
                .as("the mapped dialogue should preserve its start node")
                .isEqualTo("greeting");
        assertThat(dialogue.nodes().get("greeting").choices().getFirst().action())
                .as("the mapped choice should preserve its action")
                .isEqualTo(DialogueAction.OPEN_QUESTS);
    }

    @Test
    void loadValidatedDialogues_ShouldRejectInvalidDefinitionsBeforeMapping() throws IOException {
        // Arrange
        DialogueConfig config = validDialogue("miner_intro").startingAt("missing").build();
        when(loader.loadAll(RESOURCE_NAMES)).thenReturn(List.of(config));

        // Act
        Throwable thrown = catchThrowable(registry::loadValidatedDialogues);

        // Assert
        assertThat(thrown)
                .as("invalid dialogue links should stop catalogue construction")
                .isInstanceOf(DialogueException.class)
                .hasMessageContaining("start node does not exist: missing");
    }

    @Test
    void loadValidatedDialogues_ShouldRejectUnknownConditionEnumBeforeMapping() throws IOException {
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
                .isInstanceOf(DialogueException.class)
                .hasMessageContaining("condition.skills[1].type is unknown: MAGIC");
    }

    @Test
    void loadValidatedDialogues_ShouldWrapIoFailure() throws IOException {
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
