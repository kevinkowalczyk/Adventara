package io.github.kevinkowalczyk.adventara.dialogue.domain.session;

import io.github.kevinkowalczyk.adventara.dialogue.domain.model.Dialogue;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueNode;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import java.util.UUID;

/**
 * Immutable state of one running conversation. The revision changes whenever the conversation
 * moves to another node, so stale clicks for an earlier node can be recognised.
 *
 * @param id identity of this session
 * @param npcId NPC the player talks to
 * @param speakerName name shown for the NPC
 * @param dialogue selected dialogue
 * @param nodeKey key of the current node
 * @param visibleNode current node reduced to the choices available when it was shown
 * @param revision number of node changes so far
 * @param selectedIndex highlighted choice within the visible node
 * @param input keys held at the last input update, used for edge detection
 */
public record DialogueSession(
        UUID id,
        NpcId npcId,
        String speakerName,
        Dialogue dialogue,
        String nodeKey,
        DialogueNode visibleNode,
        int revision,
        int selectedIndex,
        DialogueInput input
) {
    /**
     * Opens a session at the dialogue's start node.
     *
     * @param id identity of the new session
     * @param held keys held when the conversation starts; they trigger nothing until released
     */
    public static DialogueSession begin(UUID id, NpcId npcId, String speakerName,
                                        Dialogue dialogue, DialogueNode visibleStart,
                                        DialogueInput held) {
        return new DialogueSession(id, npcId, speakerName, dialogue, dialogue.start(),
                visibleStart, 0, 0, held);
    }

    public DialogueSession withInput(DialogueInput next) {
        return new DialogueSession(id, npcId, speakerName, dialogue, nodeKey, visibleNode,
                revision, selectedIndex, next);
    }

    public DialogueSession withSelection(int index) {
        return new DialogueSession(id, npcId, speakerName, dialogue, nodeKey, visibleNode,
                revision, index, input);
    }

    /** Replaces the visible node of the same dialogue node after its choices changed. */
    public DialogueSession withVisibleNode(DialogueNode node, int index) {
        return new DialogueSession(id, npcId, speakerName, dialogue, nodeKey, node,
                revision, index, input);
    }

    /** Moves to another node, starting its selection at the first choice. */
    public DialogueSession atNode(String key, DialogueNode node) {
        return new DialogueSession(id, npcId, speakerName, dialogue, key, node,
                revision + 1, 0, input);
    }

    /**
     * Interprets newly pressed keys. Only rising edges count; leaving wins over confirming, which
     * wins over moving, and moving up and down at once cancels.
     *
     * @param next keys held now
     * @return the resulting transition
     */
    public InputTransition transition(DialogueInput next) {
        if (next.sneak() && !input.sneak()) {
            return InputTransition.LEAVE;
        }
        if (next.jump() && !input.jump()) {
            return InputTransition.CONFIRM;
        }
        boolean up = next.forward() && !input.forward();
        boolean down = next.backward() && !input.backward();
        if (up == down) {
            return InputTransition.NONE;
        }
        return up ? InputTransition.MOVE_UP : InputTransition.MOVE_DOWN;
    }

    /**
     * Cyclic selection after moving.
     *
     * @param direction -1 for up, 1 for down
     * @return the new selected index; unchanged when the node has no choices
     */
    public int selectionAfter(int direction) {
        int choices = visibleNode.choices().size();
        return choices == 0 ? selectedIndex : Math.floorMod(selectedIndex + direction, choices);
    }
}
