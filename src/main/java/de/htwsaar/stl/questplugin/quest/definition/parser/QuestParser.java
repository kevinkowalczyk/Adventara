package de.htwsaar.stl.questplugin.quest.definition.parser;


import de.htwsaar.stl.questplugin.quest.definition.exception.QuestParseException;
import de.htwsaar.stl.questplugin.quest.model.Quest;

import java.io.InputStream;

public interface QuestParser {

    /** Parses a Quest from an InputStream.
     *
     * @param inputStream Stream to read data from.
     * @return Quest that was read.
     * @throws QuestParseException when there's an Error parsing the Quest.
     */
    Quest parse(final InputStream inputStream) throws QuestParseException;

}