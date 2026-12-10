package io.github.kevinkowalczyk.adventara.dialogue;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueAction;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueChoiceConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueNodeConfig;

import java.util.Arrays;

/** Builds mutable YAML input models for dialogue tests without imposing a node layout. */
public final class DialogueConfigBuilder {

    private final DialogueConfig config = new DialogueConfig();

    private DialogueConfigBuilder(String dialogueId) {
        config.setId(dialogueId);
    }

    public static DialogueConfigBuilder dialogue(String dialogueId) {
        return new DialogueConfigBuilder(dialogueId);
    }

    public static DialogueConfigBuilder validDialogue(String dialogueId) {
        return dialogue(dialogueId)
                .startingAt("greeting")
                .node("greeting", "Hello.", actionChoice("Quests", DialogueAction.OPEN_QUESTS));
    }

    public DialogueConfigBuilder startingAt(String nodeKey) {
        config.setStart(nodeKey);
        return this;
    }

    public DialogueConfigBuilder node(String key, String text, DialogueChoiceConfig... choices) {
        config.getNodes().put(key, nodeConfig(text, choices));
        return this;
    }

    public DialogueConfigBuilder node(String key, DialogueNodeConfig node) {
        config.getNodes().put(key, node);
        return this;
    }

    public DialogueConfig build() {
        return config;
    }

    public static DialogueNodeConfig nodeConfig(String text, DialogueChoiceConfig... choices) {
        DialogueNodeConfig node = new DialogueNodeConfig();
        node.setText(text);
        node.setChoices(Arrays.asList(choices));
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
        choice.setAction(action.name());
        return choice;
    }

    public static DialogueChoiceConfig acceptQuestChoice(String text, QuestId questId) {
        DialogueChoiceConfig choice = actionChoice(text, DialogueAction.ACCEPT_QUEST);
        choice.setQuest(questId.value());
        return choice;
    }
    public static DialogueChoiceConfig startEncounterChoice(String text, String encounterId) {
        DialogueChoiceConfig choice = actionChoice(text, DialogueAction.START_ENCOUNTER);
        choice.setEncounter(encounterId);
        return choice;
    }

}
