package de.htwsaar.stl.questplugin.dialogue.domain.parser;

import de.htwsaar.stl.questplugin.dialogue.domain.config.DialogueConfig;

import java.io.InputStream;

public interface DialogueParser {

    DialogueConfig parse(InputStream is);

}
