package de.htwsaar.stl.adventara.dialogue.domain.service;

import de.htwsaar.stl.adventara.dialogue.domain.model.Dialogue;
import de.htwsaar.stl.adventara.dialogue.domain.model.DialogueChoice;
import de.htwsaar.stl.adventara.dialogue.domain.model.DialogueNode;
import de.htwsaar.stl.adventara.dialogue.domain.model.condition.ConditionContext;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Selects conversations and answers using cached player progress without changing it. */
public interface DialogueService {
    /**
     * Captures the player's cached quest, skill and encounter state once for a read-only
     * evaluation.
     *
     * <p>This synchronous snapshot may be requested from any thread. It does not establish player
     * execution context and does not indicate whether asynchronous player-data loading has finished.
     * Callers that require fully loaded data must check readiness separately.</p>
     *
     * @param playerId the player whose cached progress is captured
     * @return an immutable snapshot of the currently cached dialogue conditions
     */
    ConditionContext snapshot(UUID playerId);

    /**
     * Filters choices against all quest, skill and encounter conditions in configured order.
     *
     * @param playerId the player whose cached progress is evaluated
     * @param node the node containing the candidate choices
     * @return an immutable list of available choices in their original order
     */
    List<DialogueChoice> getPlayerChoices(UUID playerId, DialogueNode node);

    /**
     * Filters choices against the supplied quest, skill and encounter snapshot in configured
     * order.
     *
     * @param context the immutable player-state snapshot for this evaluation
     * @param node the node containing the candidate choices
     * @return an immutable list of available choices in their original order
     */
    List<DialogueChoice> getPlayerChoices(ConditionContext context, DialogueNode node);

    /**
     * Selects the eligible conversation with the highest priority.
     *
     * @param playerId the player whose cached progress is evaluated
     * @param candidates the NPC's candidate dialogues
     * @return the highest-priority eligible dialogue, or empty if none qualifies
     */
    Optional<Dialogue> getPlayerDialogue(UUID playerId, List<Dialogue> candidates);

    /**
     * Selects the eligible conversation with the highest priority using the supplied snapshot.
     *
     * @param context the immutable player-state snapshot for this evaluation
     * @param candidates the NPC's candidate dialogues
     * @return the highest-priority eligible dialogue, or empty if none qualifies
     */
    Optional<Dialogue> getPlayerDialogue(
            ConditionContext context,
            List<Dialogue> candidates
    );
}
