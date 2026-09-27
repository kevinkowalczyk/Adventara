package de.htwsaar.stl.questplugin.dialogue.domain.loader;

import de.htwsaar.stl.questplugin.dialogue.domain.config.DialogueConfig;

import java.io.IOException;
import java.util.List;

public interface DialogueLoader {

    List<DialogueConfig> loadAll(List<String> dialogueNames) throws IOException;

}
