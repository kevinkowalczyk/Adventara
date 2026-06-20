package de.htwsaar.stl.questplugin.quests.parser;


import de.htwsaar.stl.questplugin.quests.exception.QuestParseException;
import de.htwsaar.stl.questplugin.quests.model.Quest;
import org.springframework.stereotype.Repository;

import java.io.InputStream;

@Repository
public interface QuestParser {

    Quest parse(InputStream inputStream) throws QuestParseException;

}