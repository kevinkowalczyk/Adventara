package de.htwsaar.stl.adventara.dialogue.infrastructure.parser;

import de.htwsaar.stl.adventara.dialogue.infrastructure.config.DialogueConfig;

import java.io.InputStream;

public interface DialogueParser {

    DialogueConfig parse(InputStream is);

}
