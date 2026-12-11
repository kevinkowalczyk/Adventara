package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.npc.application.port.outbound.NpcDefinitionSource;
import io.github.kevinkowalczyk.adventara.npc.application.port.inbound.NpcCatalogQuery;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import java.util.List;
import java.util.Optional;

/** List-backed NPC catalogue implementing both the query and the source port. */
public final class InMemoryNpcCatalog implements NpcCatalogQuery, NpcDefinitionSource {
    private final List<NpcDefinition> definitions;

    public InMemoryNpcCatalog(NpcDefinition... definitions) {
        this.definitions = List.of(definitions);
    }

    /** Creates a definition at a fixed position, handy where only identity matters. */
    public static NpcDefinition npc(String id, String displayName) {
        return new NpcDefinition(NpcId.of(id), displayName, List.of(), "world", 0, 64, 0, 0);
    }

    @Override
    public Optional<NpcDefinition> find(NpcId npcId) {
        return definitions.stream().filter(definition -> definition.id().equals(npcId)).findFirst();
    }

    @Override
    public List<NpcDefinition> findByChunk(String worldName, int chunkX, int chunkZ) {
        return definitions;
    }

    @Override
    public List<NpcDefinition> all() {
        return definitions;
    }

    @Override
    public String displayNameOf(NpcId npcId) {
        return find(npcId).map(NpcDefinition::displayName)
                .filter(name -> !name.isBlank()).orElse(npcId.value());
    }
}
