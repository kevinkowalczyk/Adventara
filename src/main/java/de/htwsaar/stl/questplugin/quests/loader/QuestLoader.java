package de.htwsaar.stl.questplugin.quests.loader;

import de.htwsaar.stl.questplugin.quests.model.QuestList;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.nio.file.Path;

@Repository
public interface QuestLoader {

    QuestList loadAll(Path directory) throws IOException;

}