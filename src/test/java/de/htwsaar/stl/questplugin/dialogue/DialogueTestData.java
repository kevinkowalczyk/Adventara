package de.htwsaar.stl.questplugin.dialogue;

import de.htwsaar.stl.questplugin.dialogue.domain.config.DialogueAction;
import de.htwsaar.stl.questplugin.dialogue.domain.config.DialogueChoiceConfig;
import de.htwsaar.stl.questplugin.dialogue.domain.config.DialogueConfig;
import de.htwsaar.stl.questplugin.dialogue.domain.config.DialogueNodeConfig;

import java.util.LinkedHashMap;
import java.util.List;

/** Provides a small valid dialogue that tests can change to exercise one invalid case. */
public final class DialogueTestData {

    private DialogueTestData() {}

    public static DialogueConfig validDialogue(String id) {
        DialogueConfig dialogue = new DialogueConfig();
        dialogue.setId(id);
        dialogue.setStart("greeting");
        dialogue.setNodes(new LinkedHashMap<>());
        dialogue.getNodes().put("greeting", node("Hello.", actionChoice("Quests", DialogueAction.OPEN_QUESTS)));
        return dialogue;
    }

    public static DialogueNodeConfig node(String text, DialogueChoiceConfig... choices) {
        DialogueNodeConfig node = new DialogueNodeConfig();
        node.setText(text);
        node.setChoices(List.of(choices));
        return node;
    }

    public static DialogueChoiceConfig nextChoice(String text, String next) {
        DialogueChoiceConfig choice = new DialogueChoiceConfig();
        choice.setText(text);
        choice.setNext(next);
        return choice;
    }

    public static DialogueChoiceConfig actionChoice(String text, DialogueAction action) {
        DialogueChoiceConfig choice = new DialogueChoiceConfig();
        choice.setText(text);
        choice.setAction(action);
        return choice;
    }
}
