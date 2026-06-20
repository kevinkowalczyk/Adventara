package de.htwsaar.stl.questplugin.quests.loader;

import de.htwsaar.stl.questplugin.quests.model.Quest;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

@Repository
public interface QuestLoader {

    /** Loads a quest without validating it.
     *
     * @param directory containing the files.
     * @return List of Quests.
     * @throws IOException when directory is not found.
     */
    List<Quest> loadAll(final Path directory) throws IOException;

}