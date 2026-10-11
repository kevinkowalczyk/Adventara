package de.htwsaar.stl.adventara.dialogue.infrastructure.definition.loader;

import de.htwsaar.stl.adventara.dialogue.infrastructure.definition.config.DialogueConfig;

import java.io.IOException;
import java.util.List;

public interface DialogueLoader {

    List<DialogueConfig> loadAll(List<String> dialogueNames) throws IOException;

}
