package de.htwsaar.stl.adventara.quest.infrastructure.definition.parser;


import de.htwsaar.stl.adventara.quest.infrastructure.definition.config.QuestConfig;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.exception.QuestParseException;

import java.io.InputStream;

public interface QuestParser {

    /** Parses a raw quest configuration from an InputStream.
     *
     * @param inputStream Stream to read data from.
     * @return configuration read from YAML, not yet validated or mapped
     * @throws QuestParseException when there's an Error parsing the Quest.
     */
    QuestConfig parse(final InputStream inputStream) throws QuestParseException;

}
