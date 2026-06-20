package de.htwsaar.stl.questplugin.quests.loader;

import de.htwsaar.stl.questplugin.quests.model.Quest;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

@Repository
public interface QuestLoader {

    List<Quest> loadAll(Path directory) throws IOException;

}