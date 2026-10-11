package de.htwsaar.stl.adventara.dialogue.application.service;

import de.htwsaar.stl.adventara.dialogue.application.port.DialogueConditionSource;
import de.htwsaar.stl.adventara.dialogue.application.port.DialogueDefinitionSource;
import de.htwsaar.stl.adventara.dialogue.application.port.inbound.DialogueSelectionQuery;
import de.htwsaar.stl.adventara.dialogue.domain.model.condition.ConditionContext;
import de.htwsaar.stl.adventara.dialogue.domain.selection.DialogueSelector;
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
    public boolean hasSelectedDialogue(ConditionContext context, String npcId) {
        return selector.select(context, definitions.findByNpcId(npcId)).isPresent();
    }
}
