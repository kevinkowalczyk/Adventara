package de.htwsaar.stl.adventara.dialogue.domain.service;

import de.htwsaar.stl.adventara.dialogue.domain.model.Dialogue;
import de.htwsaar.stl.adventara.dialogue.domain.model.DialogueChoice;
import de.htwsaar.stl.adventara.dialogue.domain.model.DialogueNode;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Selects conversations and answers using cached player progress without changing it. */
public interface DialogueService {
    /**
     * Filters choices against all quest, skill and encounter conditions in configured order.
     *
     * @param playerId the player whose cached progress is evaluated
     * @param node the node containing the candidate choices
     * @return an immutable list of available choices in their original order
     */
    List<DialogueChoice> getPlayerChoices(UUID playerId, DialogueNode node);

    /**
     * Selects the eligible conversation with the highest priority.
     *
     * @param playerId the player whose cached progress is evaluated
     * @param candidates the NPC's candidate dialogues
     * @return the highest-priority eligible dialogue, or empty if none qualifies
     */
    Optional<Dialogue> getPlayerDialogue(UUID playerId, List<Dialogue> candidates);
}
