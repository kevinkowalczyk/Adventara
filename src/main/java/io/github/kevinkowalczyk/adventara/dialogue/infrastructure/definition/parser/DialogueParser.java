package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.parser;

import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueConfig;

import java.io.InputStream;

public interface DialogueParser {

    DialogueConfig parse(InputStream is);

}
