package de.htwsaar.stl.questplugin.quests.parser;


import de.htwsaar.stl.questplugin.quests.exception.QuestParseException;
import de.htwsaar.stl.questplugin.quests.model.Quest;
import org.springframework.stereotype.Repository;

import java.io.InputStream;

@Repository
public interface QuestParser {

    /** Parses a Quest from an InputStream.
     *
     * @param inputStream Stream to read data from.
     * @return Quest that was read.
     * @throws QuestParseException when there's an Error parsing the Quest.
     */
    Quest parse(InputStream inputStream) throws QuestParseException;

}