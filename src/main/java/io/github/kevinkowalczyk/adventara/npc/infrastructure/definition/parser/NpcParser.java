package io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.parser;

import io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.config.NpcFileConfig;
import java.io.InputStream;

/** Binds the YAML file to raw configuration beans without validating them. */
public interface NpcParser {
    /**
     * @param is YAML content; {@code null} yields an empty configuration
     * @return the raw configuration, whose {@code npcs} list may be null when the file has none
     */
    NpcFileConfig parse(InputStream is);
}
