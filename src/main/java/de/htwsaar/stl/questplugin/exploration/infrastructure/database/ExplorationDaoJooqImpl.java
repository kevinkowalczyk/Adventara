package de.htwsaar.stl.questplugin.exploration.infrastructure.database;

import de.htwsaar.stl.questplugin.exploration.domain.model.StructureDiscovery;
import de.htwsaar.stl.questplugin.exploration.domain.model.StructureType;
import de.htwsaar.stl.questplugin.minecraft.tracker.block.database.WorldRepository;
import de.htwsaar.stl.questplugin.playerdata.persistence.PlayerRepository;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.jooq.Query;
import org.springframework.stereotype.Repository;

import java.util.*;

import static de.htwsaar.stl.questplugin.jooq.generated.tables.PlayerDiscoveredStructures.PLAYER_DISCOVERED_STRUCTURES;


@Repository
@RequiredArgsConstructor
public class ExplorationDaoJooqImpl implements ExplorationDao {

    private final DSLContext dsl;
    private final PlayerRepository playerRepository;
    private final WorldRepository worldRepository;

    @Override
    public void insertAll(UUID player, UUID worldId, Set<StructureDiscovery> discoveries) {
        if (discoveries.isEmpty()) {
            return;
        }

        List<Query> queries = new ArrayList<>();
        long playerId = playerRepository.getOrCreate(player);
        long worldKey = worldRepository.getOrCreate(worldId);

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
    public void insert(UUID player, UUID worldId, StructureDiscovery discovery) {
        long playerId = playerRepository.getOrCreate(player);
        long worldKey = worldRepository.getOrCreate(worldId);

        dsl.insertInto(PLAYER_DISCOVERED_STRUCTURES)
                .set(PLAYER_DISCOVERED_STRUCTURES.WORLD_ID, worldKey)
                .set(PLAYER_DISCOVERED_STRUCTURES.PLAYER_ID, playerId)
                .set(PLAYER_DISCOVERED_STRUCTURES.STRUCTURE_TYPE, discovery.type().name())
                .set(PLAYER_DISCOVERED_STRUCTURES.ORIGIN_KEY, discovery.structureKey())
                .onConflictDoNothing()
                .execute();
    }

    @Override
    public Optional<StructureDiscovery> get(UUID player, UUID worldId, StructureType type, long structureKey) {
        OptionalLong id = playerRepository.findId(player);

        if (id.isEmpty()) {
            return Optional.empty();
        }

        OptionalInt worldKey = worldRepository.findId(worldId);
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
    public Set<StructureDiscovery> getAll(UUID player, UUID worldId) {
        OptionalLong id = playerRepository.findId(player);

        if (id.isEmpty()) {
            return Set.of();
        }

        OptionalInt worldKey = worldRepository.findId(worldId);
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
}
