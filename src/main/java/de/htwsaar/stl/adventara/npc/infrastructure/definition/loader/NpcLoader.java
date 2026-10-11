package de.htwsaar.stl.adventara.npc.infrastructure.definition.loader;

import de.htwsaar.stl.adventara.npc.domain.model.NpcDefinition;
import java.util.List;

/** Loads and validates the NPC definitions from the plugin data directory. */
public interface NpcLoader {
    /**
     * @return all validated NPC definitions of {@code npcs.yml}
     * @throws de.htwsaar.stl.adventara.npc.infrastructure.definition.exception.NpcException if the
     *         file cannot be read or contains invalid entries
     */
    List<NpcDefinition> loadAllNpcs();
}
