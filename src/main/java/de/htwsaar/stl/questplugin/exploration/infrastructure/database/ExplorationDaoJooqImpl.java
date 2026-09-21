package de.htwsaar.stl.questplugin.exploration.infrastructure.database;

import de.htwsaar.stl.questplugin.exploration.domain.model.StructureDiscovery;
import de.htwsaar.stl.questplugin.exploration.domain.model.StructureType;
import de.htwsaar.stl.questplugin.jooq.generated.tables.PlayerDiscoveredStructures;
import de.htwsaar.stl.questplugin.minecraft.tracker.block.database.WorldRepository;
import de.htwsaar.stl.questplugin.playerdata.persistence.PlayerRepository;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.jooq.Query;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.stream.Collectors;

import static de.htwsaar.stl.questplugin.jooq.generated.tables.PlayerDiscoveredStructures.PLAYER_DISCOVERED_STRUCTURES;


@Repository
@RequiredArgsConstructor
public class ExplorationDaoJooqImpl implements ExplorationDao {

    private final DSLContext dsl;
    private final PlayerRepository playerRepository;
    private final WorldRepository worldRepository;

    @Override
    public void insertAll(UUID player, UUID worldId, Set<StructureDiscovery> discoveries) {
        List<Query> queries = new ArrayList<>();

        OptionalLong id = playerRepository.findId(player);

        if (id.isEmpty()) {
            return;
        }

        long worldKey = worldRepository.getOrCreate(worldId);

        for (StructureDiscovery discovery : discoveries) {
            queries.add(
                    dsl.insertInto(PLAYER_DISCOVERED_STRUCTURES)
                            .set(PLAYER_DISCOVERED_STRUCTURES.WORLD_ID, worldKey)
                            .set(PLAYER_DISCOVERED_STRUCTURES.PLAYER_ID, id.getAsLong())
                            .set(PLAYER_DISCOVERED_STRUCTURES.STRUCTURE_TYPE, discovery.type().name())
                            .set(PLAYER_DISCOVERED_STRUCTURES.ORIGIN_KEY.cast(Long.class), discovery.structureKey())
            );
        }

        dsl.batch(queries).execute();
    }

    @Override
    public void insert(UUID player, UUID worldId, StructureDiscovery discovery) {
        OptionalLong id = playerRepository.findId(player);

        if (id.isEmpty()) {
            return;
        }

        long worldKey = worldRepository.getOrCreate(worldId);

        dsl.insertInto(PLAYER_DISCOVERED_STRUCTURES)
                .set(PLAYER_DISCOVERED_STRUCTURES.WORLD_ID, worldKey)
                .set(PLAYER_DISCOVERED_STRUCTURES.PLAYER_ID, id.getAsLong())
                .set(PLAYER_DISCOVERED_STRUCTURES.STRUCTURE_TYPE, discovery.type().name())
                .set(PLAYER_DISCOVERED_STRUCTURES.ORIGIN_KEY.cast(Long.class), discovery.structureKey())
                .execute();
    }

    @Override
    public Optional<StructureDiscovery> get(UUID player, UUID worldId, StructureType type, long structureKey) {
        OptionalLong id = playerRepository.findId(player);

        if (id.isEmpty()) {
            return Optional.empty();
        }

        long worldKey = worldRepository.getOrCreate(worldId);

        return Optional.ofNullable(
                dsl.select(PLAYER_DISCOVERED_STRUCTURES.STRUCTURE_TYPE, PLAYER_DISCOVERED_STRUCTURES.ORIGIN_KEY)
                        .from(PLAYER_DISCOVERED_STRUCTURES)
                        .where(PLAYER_DISCOVERED_STRUCTURES.PLAYER_ID.eq(id.getAsLong()))
                        .and(PLAYER_DISCOVERED_STRUCTURES.STRUCTURE_TYPE.eq(type.name()))
                        .and(PLAYER_DISCOVERED_STRUCTURES.WORLD_ID.eq(worldKey))
                        .and(PLAYER_DISCOVERED_STRUCTURES.ORIGIN_KEY.cast(Long.class).eq(structureKey))
                        .fetchOneInto(StructureDiscovery.class)
        );
    }

    @Override
    public Set<StructureDiscovery> getAll(UUID player, UUID worldId) {
        OptionalLong id = playerRepository.findId(player);

        if (id.isEmpty()) {
            return Set.of();
        }

        long worldKey = worldRepository.getOrCreate(worldId);

        return new HashSet<>(
                dsl.select(PLAYER_DISCOVERED_STRUCTURES.STRUCTURE_TYPE, PLAYER_DISCOVERED_STRUCTURES.ORIGIN_KEY)
                        .from(PLAYER_DISCOVERED_STRUCTURES)
                        .where(PLAYER_DISCOVERED_STRUCTURES.PLAYER_ID.eq(id.getAsLong()))
                        .and(PLAYER_DISCOVERED_STRUCTURES.WORLD_ID.eq(worldKey))
                        .fetchInto(StructureDiscovery.class)
        );
    }
}
