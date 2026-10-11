package de.htwsaar.stl.adventara.npc.application.service;

import de.htwsaar.stl.adventara.npc.application.port.NpcDefinitionSource;
import de.htwsaar.stl.adventara.npc.application.port.inbound.NpcCatalogQuery;
import de.htwsaar.stl.adventara.npc.domain.model.NpcDefinition;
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
    public Optional<NpcDefinition> find(String npcId) {
        return definitions.find(npcId);
    }

    @Override
    public List<NpcDefinition> all() {
        return definitions.all();
    }

    @Override
    public String displayNameOf(String npcId) {
        return definitions.find(npcId)
                .map(NpcDefinition::displayName)
                .filter(name -> !name.isBlank())
                .orElse(npcId);
    }
}
