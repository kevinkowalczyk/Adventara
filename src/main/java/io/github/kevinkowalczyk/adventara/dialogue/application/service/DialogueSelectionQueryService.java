package io.github.kevinkowalczyk.adventara.dialogue.application.service;

import io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound.DialogueConditionSource;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound.DialogueDefinitionSource;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.inbound.DialogueSelectionQuery;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.ConditionContext;
import io.github.kevinkowalczyk.adventara.dialogue.domain.selection.DialogueSelector;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Serves state snapshots and dialogue availability for other features. */
@Service
@RequiredArgsConstructor
public class DialogueSelectionQueryService implements DialogueSelectionQuery {
    private final DialogueConditionSource conditions;
    private final DialogueDefinitionSource definitions;
    private final DialogueSelector selector = new DialogueSelector();

    @Override
    public ConditionContext snapshot(UUID player) {
        return conditions.snapshot(player);
    }

    @Override
    public boolean hasSelectedDialogue(ConditionContext context, NpcId npcId) {
        return selector.select(context, definitions.findByNpcId(npcId)).isPresent();
    }
}
