package de.htwsaar.stl.adventara.dialogue.infrastructure.definition.registry;

import de.htwsaar.stl.adventara.dialogue.application.port.DialogueDefinitionSource;
import de.htwsaar.stl.adventara.dialogue.domain.exception.DialogueException;
import de.htwsaar.stl.adventara.dialogue.domain.model.Dialogue;
import de.htwsaar.stl.adventara.dialogue.infrastructure.definition.registry.DialogueRegistry;
import de.htwsaar.stl.adventara.npc.domain.model.NpcDefinition;
import de.htwsaar.stl.adventara.npc.domain.repository.NpcRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class InMemoryDialogueDefinitionSourceTest {

    private final DialogueRegistry registry = mock(DialogueRegistry.class);
    private final NpcRepository npcRepository = mock(NpcRepository.class);

    @Test
    void find_ShouldUseDialogueIdAndReturnEmptyForUnknownId() {
        // Arrange
        Dialogue dialogue = dialogue("miner_intro");
        when(registry.loadValidatedDialogues()).thenReturn(List.of(dialogue));
        when(npcRepository.findAll()).thenReturn(List.of());
        DialogueDefinitionSource repository = new InMemoryDialogueDefinitionSource(registry, npcRepository);

        // Act
        var found = repository.find("miner_intro");
        var missing = repository.find("unknown");

        // Assert
        assertThat(found).as("known IDs should resolve to their dialogue").contains(dialogue);
        assertThat(missing).as("unknown IDs should not resolve").isEmpty();
    }

    @Test
    void findByNpcId_ShouldResolveConfiguredDialogue() {
        // Arrange
        Dialogue dialogue = dialogue("miner_intro");
        when(registry.loadValidatedDialogues()).thenReturn(List.of(dialogue));
        when(npcRepository.findAll()).thenReturn(List.of(npc("miner", "miner_intro"), npc("farmer", null)));
        DialogueDefinitionSource repository = new InMemoryDialogueDefinitionSource(registry, npcRepository);

        // Act
        List<Dialogue> minerDialogues = repository.findByNpcId("miner");
        List<Dialogue> farmerDialogues = repository.findByNpcId("farmer");

        // Assert
        assertThat(minerDialogues).as("an NPC should resolve its configured dialogue").containsExactly(dialogue);
        assertThat(farmerDialogues).as("an NPC without a dialogue should have no result").isEmpty();
    }

    @Test
    void constructor_ShouldRejectUnknownNpcDialogueReference() {
        // Arrange
        when(registry.loadValidatedDialogues()).thenReturn(List.of(dialogue("miner_intro")));
        when(npcRepository.findAll()).thenReturn(List.of(npc("farmer", "missing")));

        // Act
        Throwable thrown = catchThrowable(() -> new InMemoryDialogueDefinitionSource(registry, npcRepository));

        // Assert
        assertThat(thrown).as("broken NPC dialogue references should fail at startup")
                .isInstanceOf(DialogueException.class)
                .hasMessageContaining("farmer")
                .hasMessageContaining("missing");
    }

    @Test
    void find_ShouldReturnEmptyForNullKeys() {
        // Arrange
        when(registry.loadValidatedDialogues()).thenReturn(List.of(dialogue("miner_intro")));
        when(npcRepository.findAll()).thenReturn(List.of(npc("miner", "miner_intro")));
        DialogueDefinitionSource repository = new InMemoryDialogueDefinitionSource(registry, npcRepository);

        // Act
        var dialogue = repository.find(null);
        List<Dialogue> npcDialogues = repository.findByNpcId(null);

        // Assert
        assertThat(dialogue).as("a null dialogue ID should have no match").isEmpty();
        assertThat(npcDialogues).as("a null NPC ID should have no match").isEmpty();
    }

    private Dialogue dialogue(String id) {
        return new Dialogue(id, "greeting", Map.of());
    }

    private NpcDefinition npc(String id, String dialogueId) {
        NpcDefinition npc = new NpcDefinition();
        npc.setId(id);
        npc.setDialogues(dialogueId == null ? List.of() : List.of(dialogueId));
        return npc;
    }
}
