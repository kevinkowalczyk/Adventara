package io.github.kevinkowalczyk.adventara.npc.infrastructure.definition;

import io.github.kevinkowalczyk.adventara.npc.application.port.inbound.NpcCatalogQuery;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.WorldReference;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.WorldReferenceSource;
import java.util.List;
import org.springframework.stereotype.Component;

/** Reports every world referenced in {@code npcs.yml}. */
@Component
public class NpcWorldReferenceSource implements WorldReferenceSource {

    private final NpcCatalogQuery npcs;

    public NpcWorldReferenceSource(NpcCatalogQuery npcs) {
        this.npcs = npcs;
    }

    @Override
    public List<WorldReference> worldReferences() {
        return npcs.all().stream()
                .map(npc -> WorldReference.inDefinition("npcs.yml", npc.id().value(), "world", npc.world()))
                .toList();
    }
}
