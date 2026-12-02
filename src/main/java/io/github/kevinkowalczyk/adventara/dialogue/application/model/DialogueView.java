package io.github.kevinkowalczyk.adventara.dialogue.application.model;

import java.util.List;

/**
 * What the player should see of a conversation node.
 *
 * @param speakerName name of the NPC
 * @param text node text
 * @param choiceTexts texts of the available choices in order
 * @param selectedIndex highlighted choice; meaningless without choices
 */
public record DialogueView(String speakerName, String text, List<String> choiceTexts,
                           int selectedIndex) {
    public DialogueView {
        choiceTexts = List.copyOf(choiceTexts);
    }
}
