package io.github.kevinkowalczyk.adventara.dialogue.domain.selection;

import io.github.kevinkowalczyk.adventara.dialogue.domain.model.Dialogue;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueChoice;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueNode;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.ConditionContext;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Finds terminal choices reachable through available navigation in one conversation. */
public final class DialogueReachability {

    private final DialogueSelector selector = new DialogueSelector();

    /** Traverses each node once, without crossing or predicting state-changing actions. */
    public List<DialogueChoice> terminalChoices(Dialogue dialogue, ConditionContext context) {
        ArrayDeque<String> pendingNodes = new ArrayDeque<>();
        Set<String> visitedNodes = new HashSet<>();
        List<DialogueChoice> terminalChoices = new ArrayList<>();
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
                } else {
                    terminalChoices.add(choice);
                }
            }
        }
        return List.copyOf(terminalChoices);
    }
}
