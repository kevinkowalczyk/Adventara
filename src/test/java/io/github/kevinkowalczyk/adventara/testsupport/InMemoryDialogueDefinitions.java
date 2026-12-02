package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.dialogue.application.port.DialogueDefinitionSource;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.Dialogue;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Map-backed dialogue catalogue for application tests. */
public final class InMemoryDialogueDefinitions implements DialogueDefinitionSource {
    private final Map<String, List<Dialogue>> byNpc = new HashMap<>();

    public void put(String npcId, Dialogue... dialogues) {
        byNpc.put(npcId, List.of(dialogues));
    }

    @Override
    public List<Dialogue> findByNpcId(String npcId) {
        return byNpc.getOrDefault(npcId, List.of());
    }

    @Override
    public Optional<Dialogue> find(String dialogueId) {
        return byNpc.values().stream().flatMap(List::stream)
                .filter(dialogue -> dialogue.id().equals(dialogueId)).findFirst();
    }
}
