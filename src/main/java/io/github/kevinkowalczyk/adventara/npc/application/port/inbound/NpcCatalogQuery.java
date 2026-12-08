package io.github.kevinkowalczyk.adventara.npc.application.port.inbound;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import java.util.List;
import java.util.Optional;

/** Read-only access to the configured NPCs for other features. */
public interface NpcCatalogQuery {
    /** @return the NPC, or empty for unknown IDs and {@code null} */
    Optional<NpcDefinition> find(NpcId npcId);

    /** @return all configured NPCs */
    List<NpcDefinition> all();

    /**
     * @param npcId NPC identity
     * @return the configured display name, or the ID when the NPC is unknown or its name is blank
     */
    String displayNameOf(NpcId npcId);
}
