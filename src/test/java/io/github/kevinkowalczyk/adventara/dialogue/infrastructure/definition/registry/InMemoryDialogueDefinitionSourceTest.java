package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.registry;

import io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound.DialogueDefinitionSource;
import io.github.kevinkowalczyk.adventara.dialogue.domain.exception.DialogueException;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.Dialogue;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueId;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.registry.DialogueRegistry;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.application.port.inbound.NpcCatalogQuery;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class InMemoryDialogueDefinitionSourceTest {

    private final DialogueRegistry registry = mock(DialogueRegistry.class);
    private final NpcCatalogQuery npcRepository = mock(NpcCatalogQuery.class);

    @Nested
    class Find {

        @Test
        void usesTheDialogueIdAndReturnsEmptyForAnUnknownId() {
            // Arrange
            Dialogue dialogue = dialogue("miner_intro");
            when(registry.loadValidatedDialogues()).thenReturn(List.of(dialogue));
            when(npcRepository.all()).thenReturn(List.of());
            DialogueDefinitionSource repository = new InMemoryDialogueDefinitionSource(registry, npcRepository);

            // Act
            var found = repository.find(DialogueId.of("miner_intro"));
            var missing = repository.find(DialogueId.of("unknown"));

            // Assert
            assertThat(found).as("known IDs should resolve to their dialogue").contains(dialogue);
            assertThat(missing).as("unknown IDs should not resolve").isEmpty();
        }

        @Test
        void returnsEmptyForNullKeys() {
            // Arrange
            when(registry.loadValidatedDialogues()).thenReturn(List.of(dialogue("miner_intro")));
            when(npcRepository.all()).thenReturn(List.of(npc("miner", "miner_intro")));
            DialogueDefinitionSource repository = new InMemoryDialogueDefinitionSource(registry, npcRepository);

            // Act
            var dialogue = repository.find(null);
            List<Dialogue> npcDialogues = repository.findByNpcId(null);

            // Assert
            assertThat(dialogue).as("a null dialogue ID should have no match").isEmpty();
            assertThat(npcDialogues).as("a null NPC ID should have no match").isEmpty();
        }
    }

    @Nested
    class FindByNpcId {

        @Test
        void resolvesTheConfiguredDialogue() {
            // Arrange
            Dialogue dialogue = dialogue("miner_intro");
            when(registry.loadValidatedDialogues()).thenReturn(List.of(dialogue));
            when(npcRepository.all()).thenReturn(List.of(npc("miner", "miner_intro"), npc("farmer", null)));
            DialogueDefinitionSource repository = new InMemoryDialogueDefinitionSource(registry, npcRepository);

            // Act
            List<Dialogue> minerDialogues = repository.findByNpcId(NpcId.of("miner"));
            List<Dialogue> farmerDialogues = repository.findByNpcId(NpcId.of("farmer"));

            // Assert
            assertThat(minerDialogues).as("an NPC should resolve its configured dialogue").containsExactly(dialogue);
            assertThat(farmerDialogues).as("an NPC without a dialogue should have no result").isEmpty();
        }
    }

    @Nested
    class Constructor {

        @Test
        void rejectsUnknownNpcDialogueReference() {
            // Arrange
            when(registry.loadValidatedDialogues()).thenReturn(List.of(dialogue("miner_intro")));
            when(npcRepository.all()).thenReturn(List.of(npc("farmer", "missing")));

            // Act
            Throwable thrown = catchThrowable(() -> new InMemoryDialogueDefinitionSource(registry, npcRepository));

            // Assert
            assertThat(thrown).as("broken NPC dialogue references should fail at startup")
                    .isInstanceOf(DialogueException.class)
                    .hasMessageContaining("farmer")
                    .hasMessageContaining("missing");
        }

        @Test
        void rejectsBlankNpcDialogueReference() {
            // Arrange
            when(registry.loadValidatedDialogues()).thenReturn(List.of(dialogue("miner_intro")));
            when(npcRepository.all()).thenReturn(List.of(npc("farmer", " ")));

            // Act
            Throwable thrown = catchThrowable(() -> new InMemoryDialogueDefinitionSource(registry, npcRepository));

            // Assert
            assertThat(thrown).as("blank NPC dialogue references should be reported as dialogue config errors")
                    .isInstanceOf(DialogueException.class)
                    .isNotInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("blank dialogue id");
        }
    }

    private Dialogue dialogue(String dialogueId) {
        return new Dialogue(DialogueId.of(dialogueId), "greeting", Map.of());
    }

    private NpcDefinition npc(String id, String dialogueId) {
        return new NpcDefinition(NpcId.of(id), null, dialogueId == null ? List.of() : List.of(dialogueId),
                "world", 0, 64, 0, 0);
    }
}
