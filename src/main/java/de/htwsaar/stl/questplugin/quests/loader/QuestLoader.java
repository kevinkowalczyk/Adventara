package de.htwsaar.stl.questplugin.quests.loader;

import de.htwsaar.stl.questplugin.quests.model.QuestList;

import java.io.IOException;
import java.nio.file.Path;

public interface QuestLoader {

    QuestList loadAll(Path directory) throws IOException;

}