package de.htwsaar.stl.adventara.dialogue.infrastructure.definition.parser;

import de.htwsaar.stl.adventara.dialogue.infrastructure.definition.config.DialogueConfig;

import java.io.InputStream;

public interface DialogueParser {

    DialogueConfig parse(InputStream is);

}
