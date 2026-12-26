package io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.parser;

import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.config.NpcFileConfig;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.DefinitionParseException;
import java.io.InputStream;

/** Binds the YAML file to raw configuration beans without validating them. */
public interface NpcParser {
    /**
     * @param inputStream YAML content
     * @return the raw configuration, whose {@code npcs} list may be null when the file has none
     * @throws DefinitionParseException if the document is malformed or has an unexpected shape
     */
    NpcFileConfig parse(InputStream inputStream);
}
