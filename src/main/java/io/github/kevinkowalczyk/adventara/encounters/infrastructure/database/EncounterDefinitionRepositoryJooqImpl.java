package io.github.kevinkowalczyk.adventara.encounters.infrastructure.database;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDefinitionRecord;
import static io.github.kevinkowalczyk.adventara.jooq.generated.Tables.ENCOUNTER_DEFINITIONS;

import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDefinitionRepository;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.OptionalLong;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

/** Stores stable database identifiers for YAML encounter definition keys. */
@Repository
@RequiredArgsConstructor
public class EncounterDefinitionRepositoryJooqImpl implements EncounterDefinitionRepository {
    private final DSLContext dsl;

    @Override
    public long upsert(EncounterDefinitionRecord definition) {
        Objects.requireNonNull(definition, "definition");
        dsl.insertInto(ENCOUNTER_DEFINITIONS, ENCOUNTER_DEFINITIONS.ENCOUNTER_KEY)
                .values(definition.definitionKey())
                .onConflict(ENCOUNTER_DEFINITIONS.ENCOUNTER_KEY)
                .doNothing()
                .execute();
        return findEncounterById(EncounterId.of(definition.definitionKey())).orElseThrow(() ->
                new IllegalStateException("Encounter definition was not created: "
                        + definition.definitionKey()));
    }

    @Override
    public OptionalLong findEncounterById(EncounterId encounterId) {
        Objects.requireNonNull(encounterId, "encounterId");
        Long id = dsl.select(ENCOUNTER_DEFINITIONS.ID)
                .from(ENCOUNTER_DEFINITIONS)
                .where(ENCOUNTER_DEFINITIONS.ENCOUNTER_KEY.eq(encounterId.value()))
                .fetchOne(ENCOUNTER_DEFINITIONS.ID);
        return id == null ? OptionalLong.empty() : OptionalLong.of(id);
    }

    @Override
    public Map<Long, EncounterId> getIdsWithNames() {
        return dsl.select(
                        ENCOUNTER_DEFINITIONS.ID,
                        ENCOUNTER_DEFINITIONS.ENCOUNTER_KEY
                        )
                .from(ENCOUNTER_DEFINITIONS)
                .fetch()
                .stream()
                .collect(Collectors.toUnmodifiableMap(
                        record -> record.get(ENCOUNTER_DEFINITIONS.ID),
                        record -> EncounterId.of(record.get(ENCOUNTER_DEFINITIONS.ENCOUNTER_KEY))));
    }
}
