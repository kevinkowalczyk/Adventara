package io.github.kevinkowalczyk.adventara.dialogue.domain.model;

import java.util.List;

public record DialogueNode(String text, List<DialogueChoice> choices) {

    public DialogueNode {
        choices = List.copyOf(choices);
    }
}
