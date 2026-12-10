package io.github.kevinkowalczyk.adventara.dialogue.application.service;

import io.github.kevinkowalczyk.adventara.dialogue.application.model.DialogueQuestOffer;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound.DialogueDefinitionSource;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.inbound.DialogueQuestOfferQuery;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.Dialogue;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueAction;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueChoice;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.ConditionContext;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound.DialogueConditionSource;
import io.github.kevinkowalczyk.adventara.dialogue.domain.selection.DialogueSelector;
import io.github.kevinkowalczyk.adventara.dialogue.domain.selection.DialogueReachability;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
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
    private final DialogueReachability reachability = new DialogueReachability();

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
    public List<DialogueQuestOffer> findReachableOffers(UUID playerId, NpcId npcId) {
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
            NpcId npcId
    ) {
        Set<DialogueQuestOffer> offers = new LinkedHashSet<>();
        for (DialogueChoice choice : reachability.terminalChoices(dialogue, context)) {
            if (choice.action() == DialogueAction.ACCEPT_QUEST && choice.quest() != null) {
                offers.add(new DialogueQuestOffer(npcId, choice.quest()));
            }
        }

        return List.copyOf(offers);
    }
}
