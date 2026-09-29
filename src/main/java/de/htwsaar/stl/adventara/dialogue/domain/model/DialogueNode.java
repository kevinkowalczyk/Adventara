package de.htwsaar.stl.adventara.dialogue.domain.model;

import java.util.List;

public record DialogueNode(String text, List<DialogueChoice> choices) {

    public DialogueNode {
        choices = List.copyOf(choices);
    }
}
