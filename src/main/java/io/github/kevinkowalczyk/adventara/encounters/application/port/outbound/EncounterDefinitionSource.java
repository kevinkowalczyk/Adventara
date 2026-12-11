package io.github.kevinkowalczyk.adventara.encounters.application.port.outbound;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.Encounter;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import java.util.Map;

/** Provides validated encounter definitions without exposing their configuration storage. */
public interface EncounterDefinitionSource {

    /**
     * Reads the startup snapshot. Safe from any thread; does not perform I/O or platform access.
     * Unknown IDs are absent and the caller must handle them explicitly.
     *
     * @return immutable, non-null catalogue indexed by unique encounter ID
     */
    Map<EncounterId, Encounter> getAll();
}
