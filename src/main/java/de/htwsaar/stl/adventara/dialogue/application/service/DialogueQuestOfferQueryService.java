package de.htwsaar.stl.adventara.dialogue.application.service;

import de.htwsaar.stl.adventara.dialogue.application.model.DialogueQuestOffer;
import de.htwsaar.stl.adventara.dialogue.application.port.DialogueDefinitionSource;
import de.htwsaar.stl.adventara.dialogue.application.port.inbound.DialogueQuestOfferQuery;
import de.htwsaar.stl.adventara.dialogue.domain.model.Dialogue;
import de.htwsaar.stl.adventara.dialogue.domain.model.DialogueAction;
import de.htwsaar.stl.adventara.dialogue.domain.model.DialogueChoice;
import de.htwsaar.stl.adventara.dialogue.domain.model.DialogueNode;
import de.htwsaar.stl.adventara.dialogue.domain.model.condition.ConditionContext;
import de.htwsaar.stl.adventara.dialogue.application.port.DialogueConditionSource;
import de.htwsaar.stl.adventara.dialogue.domain.selection.DialogueSelector;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Coordinates read-only discovery of quest offers in selected NPC conversations. */
@Service
public class DialogueQuestOfferQueryService implements DialogueQuestOfferQuery {

    private final DialogueDefinitionSource dialogueRepository;
    private final DialogueConditionSource conditions;
    private final DialogueSelector selector = new DialogueSelector();

    /**
     * Creates the query service from the dialogue definition reader and shared dialogue rules.
     *
     * @param dialogueRepository source of configured NPC conversations
     * @param conditions captures the player state conditions are evaluated against
     */
    public DialogueQuestOfferQueryService(
            DialogueDefinitionSource dialogueRepository,
            DialogueConditionSource conditions
    ) {
        this.dialogueRepository = Objects.requireNonNull(dialogueRepository);
        this.conditions = Objects.requireNonNull(conditions);
    }

    @Override
    public List<DialogueQuestOffer> findReachableOffers(UUID playerId, String npcId) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(npcId, "npcId");

        List<Dialogue> candidates = dialogueRepository.findByNpcId(npcId);
        if (candidates.isEmpty()) {
            return List.of();
        }

        ConditionContext context = conditions.snapshot(playerId);
        Dialogue dialogue = selector.select(context, candidates).orElse(null);
        if (dialogue == null) {
            return List.of();
        }

        return findReachableOffers(dialogue, context, npcId);
    }

    private List<DialogueQuestOffer> findReachableOffers(
            Dialogue dialogue,
            ConditionContext context,
            String npcId
    ) {
        // Breadth-first traversal visits each node once and follows only available, action-free edges.
        ArrayDeque<String> pendingNodes = new ArrayDeque<>();
        Set<String> visitedNodes = new HashSet<>();
        Set<DialogueQuestOffer> offers = new LinkedHashSet<>();
        pendingNodes.add(dialogue.start());

        while (!pendingNodes.isEmpty()) {
            String nodeKey = pendingNodes.removeFirst();
            if (!visitedNodes.add(nodeKey)) {
                continue;
            }

            DialogueNode node = dialogue.nodes().get(nodeKey);
            if (node == null) {
                continue;
            }

            for (DialogueChoice choice : selector.availableChoices(context, node)) {
                if (choice.next() != null) {
                    if (choice.action() == null) {
                        pendingNodes.addLast(choice.next());
                    }
                    continue;
                }

                if (choice.action() == DialogueAction.ACCEPT_QUEST && choice.quest() != null) {
                    offers.add(new DialogueQuestOffer(npcId, choice.quest()));
                }
            }
        }

        return List.copyOf(offers);
    }
}
