package io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.loader;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import java.util.List;

/** Loads and validates the NPC definitions from the plugin data directory. */
public interface NpcLoader {
    /**
     * @return all validated NPC definitions of {@code npcs.yml}; empty if the file is missing or empty
     * @throws io.github.kevinkowalczyk.adventara.npc.infrastructure.definition.exception.NpcException if the
     *         file cannot be read or parsed
     * @throws io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.InvalidDefinitionException with
     *         every problem, if an entry is invalid
     */
    List<NpcDefinition> loadAllNpcs();
}
