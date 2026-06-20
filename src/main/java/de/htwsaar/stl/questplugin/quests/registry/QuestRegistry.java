package de.htwsaar.stl.questplugin.quests.registry;

import de.htwsaar.stl.questplugin.quests.model.Quest;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

@Repository
public interface QuestRegistry {

    List<Quest> loadValidatedQuests(Path dir) throws IOException;

}
