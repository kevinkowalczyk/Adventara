package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.parser;

import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueConfig;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.DefinitionParseException;

import java.io.InputStream;

public interface DialogueParser {

    /**
     * Reads one raw dialogue definition without semantic validation or domain mapping.
     *
     * @return parsed config, or null for an empty document to be reported by validation
     * @throws DefinitionParseException if the document is malformed or has an unexpected shape
     */
    DialogueConfig parse(InputStream inputStream);

}
