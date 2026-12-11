package io.github.kevinkowalczyk.adventara.dialogue.application.service;

import io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound.DialogueDefinitionSource;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.inbound.DialogueQuestMenuQuery;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueAction;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.ConditionContext;
import io.github.kevinkowalczyk.adventara.dialogue.domain.selection.DialogueReachability;
import io.github.kevinkowalczyk.adventara.dialogue.domain.selection.DialogueSelector;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import java.util.Objects;
import org.springframework.stereotype.Service;

/** Reads explicit quest-menu routes from the conversation selected for the caller's snapshot. */
@Service
public class DialogueQuestMenuQueryService implements DialogueQuestMenuQuery {

    private final DialogueDefinitionSource definitions;
    private final DialogueSelector selector = new DialogueSelector();
    private final DialogueReachability reachability = new DialogueReachability();

    public DialogueQuestMenuQueryService(DialogueDefinitionSource definitions) {
        this.definitions = Objects.requireNonNull(definitions);
    }

    @Override
    public boolean isReachable(ConditionContext context, NpcId npcId) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(npcId, "npcId");
        return selector.select(context, definitions.findByNpcId(npcId))
                .map(dialogue -> reachability.terminalChoices(dialogue, context).stream()
                        .anyMatch(choice -> choice.action() == DialogueAction.OPEN_QUESTS))
                .orElse(false);
    }
}
