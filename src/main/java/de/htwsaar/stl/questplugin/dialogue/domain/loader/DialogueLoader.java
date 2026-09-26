package de.htwsaar.stl.questplugin.dialogue.domain.loader;

import de.htwsaar.stl.questplugin.dialogue.domain.model.DialogueChoice;

import java.util.List;

public interface DialogueLoader {

    List<DialogueChoice> loadAll(List<String> dialogueNames);

}
