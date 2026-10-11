package de.htwsaar.stl.adventara.encounters.application.service;

import de.htwsaar.stl.adventara.encounters.application.port.EncounterDefinitionSource;
import de.htwsaar.stl.adventara.encounters.application.port.inbound.EncounterCatalogQuery;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Serves the configured encounter IDs from the validated definition catalogue. */
@Service
@RequiredArgsConstructor
public class EncounterCatalogQueryService implements EncounterCatalogQuery {
    private final EncounterDefinitionSource definitions;

    @Override
    public Set<String> encounterIds() {
        return Set.copyOf(definitions.getAll().keySet());
    }
}
