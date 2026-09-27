package de.htwsaar.stl.questplugin.dialogue.domain.model;

import java.util.List;

public record DialogueNode(String text, List<DialogueChoice> choices) {

    public DialogueNode {
        choices = List.copyOf(choices);
    }
}
