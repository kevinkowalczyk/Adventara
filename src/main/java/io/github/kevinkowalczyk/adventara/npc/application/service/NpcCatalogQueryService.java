package io.github.kevinkowalczyk.adventara.npc.application.service;

import io.github.kevinkowalczyk.adventara.npc.application.port.outbound.NpcDefinitionSource;
import io.github.kevinkowalczyk.adventara.npc.application.port.inbound.NpcCatalogQuery;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Serves the NPC catalogue and the display-name fallback shared by all features. */
@Service
@RequiredArgsConstructor
public class NpcCatalogQueryService implements NpcCatalogQuery {
    private final NpcDefinitionSource definitions;

    @Override
    public Optional<NpcDefinition> find(NpcId npcId) {
        return definitions.find(npcId);
    }

    @Override
    public List<NpcDefinition> all() {
        return definitions.all();
    }

    @Override
    public String displayNameOf(NpcId npcId) {
        return definitions.find(npcId)
                .map(NpcDefinition::displayName)
                .filter(name -> !name.isBlank())
                .orElse(npcId.value());
    }
}
