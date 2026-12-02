package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.loader;

import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;

import java.io.IOException;
import java.util.List;

public interface QuestLoader {

    /** Loads quest configurations without validating them.
     *
     * @return configurations read from YAML
     * @throws IOException if resource isn't available
     */
    List<QuestConfig> loadAll(List<String> resourceNames) throws IOException;

}
