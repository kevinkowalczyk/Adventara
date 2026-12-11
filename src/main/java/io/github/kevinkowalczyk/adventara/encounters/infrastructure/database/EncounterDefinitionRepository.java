package io.github.kevinkowalczyk.adventara.encounters.infrastructure.database;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDefinitionRecord;
import java.util.Map;
import java.util.OptionalLong;

/** Resolves stable YAML encounter keys to internal database identifiers. */
public interface EncounterDefinitionRepository {
    /**
     * Creates a definition if missing and otherwise preserves its existing identity.
     *
     * @param definition the encounter's nonblank YAML definition key
     * @return the existing or newly generated database ID
     */
    long upsert(EncounterDefinitionRecord definition);

    /**
     * Finds a database ID without creating the definition.
     *
     * @param encounterId the YAML definition key, not the numeric database ID
     * @return the database ID, or empty when no definition exists
     */
    OptionalLong findEncounterById(EncounterId encounterId);

    /**
     * Lists the persisted catalogue without modifying it.
     *
     * @return an immutable map of database IDs to YAML definition IDs
     */
    Map<Long, EncounterId> getIdsWithNames();
}
