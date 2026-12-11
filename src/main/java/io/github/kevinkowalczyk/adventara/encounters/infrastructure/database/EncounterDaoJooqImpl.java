package io.github.kevinkowalczyk.adventara.encounters.infrastructure.database;

import static io.github.kevinkowalczyk.adventara.jooq.generated.Tables.ENCOUNTER_DEFINITIONS;
import static io.github.kevinkowalczyk.adventara.jooq.generated.Tables.ENCOUNTER_STATUS;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDao;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDefinitionRepository;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.PlayerEncounterStatuses;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerRepository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalLong;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.jooq.Query;
import org.jooq.impl.DSL;
import org.springframework.stereotype.Repository;

/** Persists one status per player and encounter while keeping reads free of writes. */
@Repository
@RequiredArgsConstructor
public class EncounterDaoJooqImpl implements EncounterDao {
    private final DSLContext dsl;
    private final EncounterDefinitionRepository definitionRepository;
    private final PlayerRepository playerRepository;

    @Override
    public void savePlayer(PlayerEncounterStatuses outcomes) {
        UUID playerId = outcomes.player();

        Map<EncounterId, EncounterStatus> snapshot = outcomes.statuses();
        if (snapshot.isEmpty()) {
            return;
        }

        Map<Long, EncounterStatus> knownStatuses = resolveKnownStatuses(snapshot);
        if (knownStatuses.isEmpty()) {
            return;
        }

        long player = playerRepository.getOrCreate(playerId);

        dsl.transaction(configuration -> {
            DSLContext transaction = DSL.using(configuration);
            List<Query> queries = new ArrayList<>(knownStatuses.size());
            knownStatuses.forEach((definitionId, status) -> queries.add(
                    transaction.insertInto(ENCOUNTER_STATUS,
                                    ENCOUNTER_STATUS.PLAYER_ID,
                                    ENCOUNTER_STATUS.ENCOUNTER_DEFINITION_ID,
                                    ENCOUNTER_STATUS.ENCOUNTER_STATUS_)
                            .values(player, definitionId, status.name())
                            .onConflict(ENCOUNTER_STATUS.PLAYER_ID,
                                    ENCOUNTER_STATUS.ENCOUNTER_DEFINITION_ID)
                            .doUpdate()
                            .set(ENCOUNTER_STATUS.ENCOUNTER_STATUS_, status.name())));
            transaction.batch(queries).execute();
        });
    }

    @Override
    public PlayerEncounterStatuses readPlayerEncounters(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");

        OptionalLong player = playerRepository.findId(playerId);
        Map<EncounterId, EncounterStatus> statuses = new LinkedHashMap<>();

        dsl.select(ENCOUNTER_DEFINITIONS.ENCOUNTER_KEY, ENCOUNTER_STATUS.ENCOUNTER_STATUS_)
                .from(ENCOUNTER_DEFINITIONS)
                .leftJoin(ENCOUNTER_STATUS)
                .on(ENCOUNTER_STATUS.ENCOUNTER_DEFINITION_ID.eq(ENCOUNTER_DEFINITIONS.ID))
                .and(player.isPresent()
                        ? ENCOUNTER_STATUS.PLAYER_ID.eq(player.getAsLong())
                        : DSL.falseCondition())
                .fetch()
                .forEach(record -> {
                            String status = record.get(ENCOUNTER_STATUS.ENCOUNTER_STATUS_);
                            statuses.put(EncounterId.of(record.get(ENCOUNTER_DEFINITIONS.ENCOUNTER_KEY)),
                                    status == null
                                            ? EncounterStatus.INCOMPLETE
                                            : EncounterStatus.valueOf(status)
                            );
                        }
                );

        return new PlayerEncounterStatuses(playerId, statuses);
    }

    /** Resolves registered definitions and ignores keys that have not been persisted. */
    private Map<Long, EncounterStatus> resolveKnownStatuses(Map<EncounterId, EncounterStatus> statuses) {
        Map<Long, EncounterStatus> knownStatuses = new LinkedHashMap<>();
        definitionRepository.getIdsWithNames().forEach((id, key) -> {
            EncounterStatus status = statuses.get(key);
            if (status != null) {
                knownStatuses.put(id, status);
            }
        });
        return knownStatuses;
    }
}
