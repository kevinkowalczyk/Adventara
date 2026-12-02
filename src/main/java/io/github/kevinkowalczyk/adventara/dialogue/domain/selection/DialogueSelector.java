package io.github.kevinkowalczyk.adventara.dialogue.domain.selection;

import io.github.kevinkowalczyk.adventara.dialogue.domain.model.Dialogue;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueChoice;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueNode;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.ConditionContext;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Pure selection rules over an immutable snapshot of the player's progress. */
public final class DialogueSelector {

    /**
     * Picks the available dialogue with the highest priority. Among equal priorities the first
     * candidate in the given order wins.
     *
     * @param context captured player state
     * @param candidates dialogues of one NPC in configured order
     * @return the selected dialogue, or empty when none is available
     */
    public Optional<Dialogue> select(ConditionContext context, List<Dialogue> candidates) {
        return candidates.stream()
                .filter(dialogue -> dialogue.isAvailable(context))
                .max(Comparator.comparingInt(Dialogue::priority));
    }

    /**
     * @param context captured player state
     * @param node node whose choices are filtered
     * @return the choices whose conditions are met, in configured order
     */
    public List<DialogueChoice> availableChoices(ConditionContext context, DialogueNode node) {
        return node.choices().stream()
                .filter(choice -> choice.isAvailable(context))
                .toList();
    }

    /**
     * @param context captured player state
     * @param node node to present
     * @return a copy of the node containing only the available choices
     */
    public DialogueNode visibleNode(ConditionContext context, DialogueNode node) {
        return new DialogueNode(node.text(), availableChoices(context, node));
    }
}
