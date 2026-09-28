package de.htwsaar.stl.adventara.dialogue.infrastructure.loader;

import de.htwsaar.stl.adventara.dialogue.infrastructure.config.DialogueConfig;

import java.io.IOException;
import java.util.List;

public interface DialogueLoader {

    List<DialogueConfig> loadAll(List<String> dialogueNames) throws IOException;

}
