package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser;

import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.DefinitionParseException;

import java.io.InputStream;

public interface QuestParser {

    /** Parses a raw quest configuration from an InputStream.
     *
     * @param inputStream Stream to read data from.
     * @return configuration read from YAML, not yet validated or mapped; null for an empty document
     * @throws DefinitionParseException if the document is malformed or has an unexpected shape
     */
    QuestConfig parse(InputStream inputStream);

}
