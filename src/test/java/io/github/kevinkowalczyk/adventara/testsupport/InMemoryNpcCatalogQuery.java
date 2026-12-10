package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.npc.application.port.inbound.NpcCatalogQuery;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Minimal NPC query fake backed by the supplied static definitions. */
public final class InMemoryNpcCatalogQuery implements NpcCatalogQuery {
    private final Map<NpcId, NpcDefinition> definitions;

    public InMemoryNpcCatalogQuery(NpcDefinition... definitions) {
        this.definitions = java.util.Arrays.stream(definitions)
                .collect(java.util.stream.Collectors.toUnmodifiableMap(NpcDefinition::id, value -> value));
    }

    @Override
    public Optional<NpcDefinition> find(NpcId npcId) {
        return Optional.ofNullable(definitions.get(npcId));
    }

    @Override
    public List<NpcDefinition> all() {
        return List.copyOf(definitions.values());
    }

    @Override
    public String displayNameOf(NpcId npcId) {
        return find(npcId).map(NpcDefinition::displayName)
                .filter(name -> !name.isBlank()).orElse(npcId.value());
    }
}
