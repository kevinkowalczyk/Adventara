package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.registry;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound.DialogueDefinitionSource;
import io.github.kevinkowalczyk.adventara.dialogue.domain.exception.DialogueException;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.Dialogue;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueId;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.registry.DialogueRegistry;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.application.port.inbound.NpcCatalogQuery;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class InMemoryDialogueDefinitionSource implements DialogueDefinitionSource {

    private final Map<DialogueId, Dialogue> dialoguesById;
    private final Map<NpcId, List<Dialogue>> dialoguesByNpcId;

    public InMemoryDialogueDefinitionSource(DialogueRegistry registry, NpcCatalogQuery npcCatalog) {
        Map<DialogueId, Dialogue> byId = new LinkedHashMap<>();

        for (Dialogue dialogue : registry.loadValidatedDialogues()) {
            if (byId.putIfAbsent(dialogue.id(), dialogue) != null) {
                throw new DialogueException("Duplicate dialogue id: " + dialogue.id());
            }
        }

        dialoguesById = Map.copyOf(byId);

        Map<NpcId, List<Dialogue>> byNpcId = new LinkedHashMap<>();
        ConfigProblems problems = new ConfigProblems();
        for (NpcDefinition npc : npcCatalog.all()) {
            byNpcId.put(npc.id(), dialoguesOf(npc, problems.in("npcs.yml", npc.id().value())));
        }
        problems.throwIfAny("NPC validation failed");
        dialoguesByNpcId = Map.copyOf(byNpcId);
    }

    /** NpcDefinition keeps raw strings, because npc.domain cannot depend on dialogue.domain; convert here. */
    private List<Dialogue> dialoguesOf(NpcDefinition npc, ConfigProblems problems) {
        List<Dialogue> dialogues = new ArrayList<>();
        problems.each("dialogues", npc.dialogueIds(), (path, id) -> {
            if (!problems.notBlank(path, id)) {
                return;
            }
            Dialogue dialogue = dialoguesById.get(DialogueId.of(id));
            if (dialogue == null) {
                problems.add(path, "does not exist: " + id);
            } else {
                dialogues.add(dialogue);
            }
        });
        return dialogues;
    }

    @Override
    public List<Dialogue> findByNpcId(NpcId npcId) {

        if (npcId == null) {
            return List.of();
        }

        List<Dialogue> dialogues = dialoguesByNpcId.get(npcId);
        return dialogues == null ? List.of() : dialogues;
    }

    @Override
    public Optional<Dialogue> find(DialogueId dialogueId) {
        if (dialogueId == null) {
            return Optional.empty();
        }

        return Optional.ofNullable(dialoguesById.get(dialogueId));
    }
}
