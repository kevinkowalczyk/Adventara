package io.github.kevinkowalczyk.adventara.encounters.application.port.inbound;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import java.util.Set;

/** Read-only access to the configured encounter identities, used to validate references. */
public interface EncounterCatalogQuery {
    /** @return immutable IDs of all configured encounters */
    Set<EncounterId> encounterIds();
}
