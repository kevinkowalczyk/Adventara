package io.github.kevinkowalczyk.adventara.encounters.application.service;

import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterDefinitionSource;
import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterCatalogQuery;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Serves the configured encounter IDs from the validated definition catalogue. */
@Service
@RequiredArgsConstructor
public class EncounterCatalogQueryService implements EncounterCatalogQuery {
    private final EncounterDefinitionSource definitions;

    @Override
    public Set<EncounterId> encounterIds() {
        return Set.copyOf(definitions.getAll().keySet());
    }
}
