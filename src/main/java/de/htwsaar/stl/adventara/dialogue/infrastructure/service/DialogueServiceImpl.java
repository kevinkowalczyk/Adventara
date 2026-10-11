package de.htwsaar.stl.adventara.dialogue.infrastructure.service;

import de.htwsaar.stl.adventara.dialogue.domain.model.Dialogue;
import de.htwsaar.stl.adventara.dialogue.domain.model.DialogueChoice;
import de.htwsaar.stl.adventara.dialogue.domain.model.DialogueNode;
import de.htwsaar.stl.adventara.dialogue.domain.model.condition.ConditionContext;
import de.htwsaar.stl.adventara.dialogue.domain.selection.DialogueSelector;
import de.htwsaar.stl.adventara.dialogue.infrastructure.adapter.PlayerProgressConditionSource;
import de.htwsaar.stl.adventara.dialogue.domain.service.DialogueService;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DialogueServiceImpl implements DialogueService {

    private final PlayerProgressConditionSource conditions;
    private final DialogueSelector selector = new DialogueSelector();

    @Override
    public List<DialogueChoice> getPlayerChoices(UUID playerId, DialogueNode node) {
        return selector.availableChoices(snapshot(playerId), node);
    }

    @Override
    public List<DialogueChoice> getPlayerChoices(ConditionContext context, DialogueNode node) {
        return selector.availableChoices(context, node);
    }

    @Override
    public Optional<Dialogue> getPlayerDialogue(UUID playerId, List<Dialogue> candidates) {
        return getPlayerDialogue(snapshot(playerId), candidates);
    }

    @Override
    public Optional<Dialogue> getPlayerDialogue(
            ConditionContext context,
            List<Dialogue> candidates
    ) {
        return selector.select(context, candidates);
    }

    @Override
    public ConditionContext snapshot(UUID playerId) {
        return conditions.snapshot(playerId);
    }

    /** Captures cached player progress once for consistent filtering within this evaluation. */
}
