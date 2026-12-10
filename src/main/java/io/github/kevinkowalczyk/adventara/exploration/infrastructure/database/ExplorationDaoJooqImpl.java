package io.github.kevinkowalczyk.adventara.exploration.infrastructure.database;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.WorldRepository;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.PlayerDiscoveries;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureDiscovery;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerRepository;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.jooq.Query;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.stream.Collectors;

import static io.github.kevinkowalczyk.adventara.jooq.generated.tables.PlayerDiscoveredStructures.PLAYER_DISCOVERED_STRUCTURES;
import static io.github.kevinkowalczyk.adventara.jooq.generated.tables.Worlds.WORLDS;


@Repository
@RequiredArgsConstructor
public class ExplorationDaoJooqImpl implements ExplorationDao {

    private final DSLContext dsl;
    private final PlayerRepository playerRepository;
    private final WorldRepository worldRepository;

    @Override
    public void insertAll(UUID player, WorldId worldId, Set<StructureDiscovery> discoveries) {
        if (discoveries.isEmpty()) {
            return;
        }

        List<Query> queries = new ArrayList<>();
        long playerId = playerRepository.getOrCreate(player);
        long worldKey = worldRepository.getOrCreate(worldId.value());

        for (StructureDiscovery discovery : discoveries) {
            queries.add(
                    dsl.insertInto(PLAYER_DISCOVERED_STRUCTURES)
                            .set(PLAYER_DISCOVERED_STRUCTURES.WORLD_ID, worldKey)
                            .set(PLAYER_DISCOVERED_STRUCTURES.PLAYER_ID, playerId)
                            .set(PLAYER_DISCOVERED_STRUCTURES.STRUCTURE_TYPE, discovery.type().name())
                            .set(PLAYER_DISCOVERED_STRUCTURES.ORIGIN_KEY, discovery.structureKey())
                            .onConflictDoNothing()
            );
        }

        dsl.batch(queries).execute();
    }

    @Override
    public void insert(UUID player, WorldId worldId, StructureDiscovery discovery) {
        long playerId = playerRepository.getOrCreate(player);
        long worldKey = worldRepository.getOrCreate(worldId.value());

        dsl.insertInto(PLAYER_DISCOVERED_STRUCTURES)
                .set(PLAYER_DISCOVERED_STRUCTURES.WORLD_ID, worldKey)
                .set(PLAYER_DISCOVERED_STRUCTURES.PLAYER_ID, playerId)
                .set(PLAYER_DISCOVERED_STRUCTURES.STRUCTURE_TYPE, discovery.type().name())
                .set(PLAYER_DISCOVERED_STRUCTURES.ORIGIN_KEY, discovery.structureKey())
                .onConflictDoNothing()
                .execute();
    }

    @Override
    public Optional<StructureDiscovery> get(UUID player, WorldId worldId, StructureType type, long structureKey) {
        OptionalLong id = playerRepository.findId(player);

        if (id.isEmpty()) {
            return Optional.empty();
        }

        OptionalInt worldKey = worldRepository.findId(worldId.value());
        if (worldKey.isEmpty()) {
            return Optional.empty();
        }

        return dsl.select(
                        PLAYER_DISCOVERED_STRUCTURES.STRUCTURE_TYPE,
                        PLAYER_DISCOVERED_STRUCTURES.ORIGIN_KEY
                )
                .from(PLAYER_DISCOVERED_STRUCTURES)
                .where(PLAYER_DISCOVERED_STRUCTURES.PLAYER_ID.eq(id.getAsLong()))
                .and(PLAYER_DISCOVERED_STRUCTURES.STRUCTURE_TYPE.eq(type.name()))
                .and(PLAYER_DISCOVERED_STRUCTURES.WORLD_ID.eq((long) worldKey.getAsInt()))
                .and(PLAYER_DISCOVERED_STRUCTURES.ORIGIN_KEY.eq(structureKey))
                .fetchOptional(record -> new StructureDiscovery(
                        StructureType.valueOf(record.value1()),
                        record.value2()
                ));
    }

    @Override
    public Set<StructureDiscovery> getAll(UUID player, WorldId worldId) {
        OptionalLong id = playerRepository.findId(player);

        if (id.isEmpty()) {
            return Set.of();
        }

        OptionalInt worldKey = worldRepository.findId(worldId.value());
        if (worldKey.isEmpty()) {
            return Set.of();
        }

        return dsl.select(
                        PLAYER_DISCOVERED_STRUCTURES.STRUCTURE_TYPE,
                        PLAYER_DISCOVERED_STRUCTURES.ORIGIN_KEY
                )
                .from(PLAYER_DISCOVERED_STRUCTURES)
                .where(PLAYER_DISCOVERED_STRUCTURES.PLAYER_ID.eq(id.getAsLong()))
                .and(PLAYER_DISCOVERED_STRUCTURES.WORLD_ID.eq((long) worldKey.getAsInt()))
                .fetchSet(record -> new StructureDiscovery(
                        StructureType.valueOf(record.value1()),
                        record.value2()
                ));
    }

    @Override
    public PlayerDiscoveries getAll(UUID player) {
        OptionalLong id = playerRepository.findId(player);

        if (id.isEmpty()) {
            return PlayerDiscoveries.empty(player);
        }

        Map<WorldId, Set<StructureDiscovery>> discoveriesByWorld = dsl.select(
                        WORLDS.UUID,
                        PLAYER_DISCOVERED_STRUCTURES.STRUCTURE_TYPE,
                        PLAYER_DISCOVERED_STRUCTURES.ORIGIN_KEY
                )
                .from(PLAYER_DISCOVERED_STRUCTURES)
                .join(WORLDS)
                .on(PLAYER_DISCOVERED_STRUCTURES.WORLD_ID.eq(WORLDS.ID))
                .where(PLAYER_DISCOVERED_STRUCTURES.PLAYER_ID.eq(id.getAsLong()))
                .fetch()
                .stream()
                .collect(Collectors.groupingBy(
                        record -> WorldId.of(UUID.fromString(record.value1())),
                        Collectors.mapping(
                                record -> new StructureDiscovery(
                                        StructureType.valueOf(record.value2()),
                                        record.value3()
                                ),
                                Collectors.toUnmodifiableSet()
                        )
                ));

        return new PlayerDiscoveries(player, discoveriesByWorld);
    }
}
