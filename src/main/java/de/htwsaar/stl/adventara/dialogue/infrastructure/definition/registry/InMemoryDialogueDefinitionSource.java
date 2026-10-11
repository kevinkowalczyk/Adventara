package de.htwsaar.stl.adventara.dialogue.infrastructure.definition.registry;

import de.htwsaar.stl.adventara.dialogue.application.port.DialogueDefinitionSource;
import de.htwsaar.stl.adventara.dialogue.domain.exception.DialogueException;
import de.htwsaar.stl.adventara.dialogue.domain.model.Dialogue;
import de.htwsaar.stl.adventara.dialogue.infrastructure.definition.registry.DialogueRegistry;
import de.htwsaar.stl.adventara.npc.domain.model.NpcDefinition;
import de.htwsaar.stl.adventara.npc.domain.repository.NpcRepository;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class InMemoryDialogueDefinitionSource implements DialogueDefinitionSource {

    private final Map<String, Dialogue> dialoguesById;
    private final Map<String, List<Dialogue>> dialoguesByNpcId;

    public InMemoryDialogueDefinitionSource(DialogueRegistry registry, NpcRepository npcRepository) {
        Map<String, Dialogue> byId = new LinkedHashMap<>();

        for (Dialogue dialogue : registry.loadValidatedDialogues()) {
            if (byId.putIfAbsent(dialogue.id(), dialogue) != null) {
                throw new DialogueException("Duplicate dialogue id: " + dialogue.id());
            }
        }

        dialoguesById = Map.copyOf(byId);

        Map<String, List<Dialogue>> byNpcId = new LinkedHashMap<>();
        for (NpcDefinition npc : npcRepository.findAll()) {
            List<String> dialogueIds = npc.getDialogues();

            if (dialogueIds == null) {
                continue;
            }

            List<Dialogue> dialogues = new ArrayList<>();

            for (String dialogueId : dialogueIds) {
                Dialogue dialogue = dialoguesById.get(dialogueId);

                if (dialogue == null) {
                    throw new DialogueException("NPC " + npc.getId()
                            + " references unknown dialogue " + dialogueId);
                }

                dialogues.add(dialogue);
            }

            byNpcId.put(npc.getId(), dialogues);
        }
        dialoguesByNpcId = Map.copyOf(byNpcId);
    }

    @Override
    public List<Dialogue> findByNpcId(String npcId) {

        if (npcId == null) {
            return List.of();
        }

        List<Dialogue> dialogues = dialoguesByNpcId.get(npcId);
        return dialogues == null ? List.of() : dialogues;
    }

    @Override
    public Optional<Dialogue> find(String dialogueId) {
        if (dialogueId == null) {
            return Optional.empty();
        }

        return Optional.ofNullable(dialoguesById.get(dialogueId));
    }
}
