package de.htwsaar.stl.questplugin.quests.parser;


import de.htwsaar.stl.questplugin.quests.exception.QuestParseException;
import de.htwsaar.stl.questplugin.quests.model.Quest;

import java.io.InputStream;

public interface QuestParser {

    Quest parse(InputStream inputStream) throws QuestParseException;

}