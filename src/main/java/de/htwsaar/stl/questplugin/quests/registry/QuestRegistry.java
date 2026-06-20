package de.htwsaar.stl.questplugin.quests.registry;

import de.htwsaar.stl.questplugin.quests.model.Quest;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

@Repository
public interface QuestRegistry {

    /** Loads quests and validates them. Errors when a quest couldn't be successfully validated.
     *
     * @param dir Path to the directory containing the quests.
     * @return List of validated Quests.
     * @throws IOException when dir is not found.
     */
    List<Quest> loadValidatedQuests(final Path dir) throws IOException;

}
