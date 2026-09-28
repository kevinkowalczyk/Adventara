package de.htwsaar.stl.adventara.dialogue.infrastructure.repository;

import de.htwsaar.stl.adventara.dialogue.domain.exception.DialogueException;
import de.htwsaar.stl.adventara.dialogue.domain.model.Dialogue;
import de.htwsaar.stl.adventara.dialogue.infrastructure.registry.DialogueRegistry;
import de.htwsaar.stl.adventara.npc.domain.model.NpcDefinition;
import de.htwsaar.stl.adventara.npc.domain.repository.NpcRepository;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class YamlDialogueRepository implements DialogueRepository {

    private final Map<String, Dialogue> dialoguesById;
    private final Map<String, Dialogue> dialoguesByNpcId;

    public YamlDialogueRepository(DialogueRegistry registry, NpcRepository npcRepository) {
        Map<String, Dialogue> byId = new LinkedHashMap<>();

        for (Dialogue dialogue : registry.loadValidatedDialogues()) {
            if (byId.putIfAbsent(dialogue.id(), dialogue) != null) {
                throw new DialogueException("Duplicate dialogue id: " + dialogue.id());
            }
        }

        dialoguesById = Map.copyOf(byId);

        Map<String, Dialogue> byNpcId = new LinkedHashMap<>();
        for (NpcDefinition npc : npcRepository.findAll()) {
            String dialogueId = npc.getDialogue();

            if (dialogueId == null) {
                continue;
            }

            Dialogue dialogue = dialoguesById.get(dialogueId);

            if (dialogue == null) {
                throw new DialogueException("NPC " + npc.getId()
                        + " references unknown dialogue " + dialogueId);
            }

            byNpcId.put(npc.getId(), dialogue);
        }
        dialoguesByNpcId = Map.copyOf(byNpcId);
    }

    @Override
    public List<Dialogue> findByNpcId(String npcId) {

        if (npcId == null) {
            return List.of();
        }

        Dialogue dialogue = dialoguesByNpcId.get(npcId);
        return dialogue == null ? List.of() : List.of(dialogue);
    }

    @Override
    public Optional<Dialogue> find(String dialogueId) {
        if (dialogueId == null) {
            return Optional.empty();
        }

        return Optional.ofNullable(dialoguesById.get(dialogueId));
    }
}
