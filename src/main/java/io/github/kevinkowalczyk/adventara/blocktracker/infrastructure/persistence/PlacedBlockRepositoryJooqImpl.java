package io.github.kevinkowalczyk.adventara.blocktracker.infrastructure.persistence;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.blocktracker.infrastructure.serialization.BlockSetSerializer;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.WorldRepository;
import it.unimi.dsi.fastutil.ints.IntSet;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Table;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.ConcurrentHashMap;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

/**
 * Called only from the blocktracker persistence executor, so world lookups and creation
 * never run on the server thread. Reads leave unknown worlds alone; the first save creates them.
 */
@Repository
@RequiredArgsConstructor
public class PlacedBlockRepositoryJooqImpl implements PlacedBlockRepository {

    private static final Table<Record> PLACED_BLOCKS = table("placed_blocks");
    private static final Field<Integer> WORLD_ID = field("world_id", Integer.class);
    private static final Field<Long> CHUNK_KEY = field("chunk_key", Long.class);
    private static final Field<byte[]> BLOCKS = field("blocks", byte[].class);

    private final DSLContext dsl;
    private final WorldRepository worldRepository;
    private final Map<WorldId, Integer> worldIds = new ConcurrentHashMap<>();

    @Override
    public Optional<IntSet> find(WorldId world, long chunkKey) {
        OptionalInt worldId = existingWorldId(world);
        if (worldId.isEmpty()) {
            return Optional.empty();
        }
        return dsl.select(BLOCKS)
                .from(PLACED_BLOCKS)
                .where(WORLD_ID.eq(worldId.getAsInt()))
                .and(CHUNK_KEY.eq(chunkKey))
                .fetchOptional(BLOCKS)
                .map(BlockSetSerializer::deserialize);
    }

    @Override
    public void save(WorldId world, long chunkKey, IntSet blocks) {
        int worldId = worldIds.computeIfAbsent(world, id -> worldRepository.getOrCreate(id.value()));
        byte[] data = BlockSetSerializer.serialize(blocks);

        dsl.insertInto(PLACED_BLOCKS)
                .set(WORLD_ID, worldId)
                .set(CHUNK_KEY, chunkKey)
                .set(BLOCKS, data)
                .onConflict(WORLD_ID, CHUNK_KEY)
                .doUpdate()
                .set(BLOCKS, data)
                .execute();
    }

    @Override
    public void delete(WorldId world, long chunkKey) {
        OptionalInt worldId = existingWorldId(world);
        if (worldId.isEmpty()) {
            return;
        }
        dsl.deleteFrom(PLACED_BLOCKS)
                .where(WORLD_ID.eq(worldId.getAsInt()))
                .and(CHUNK_KEY.eq(chunkKey))
                .execute();
    }

    private OptionalInt existingWorldId(WorldId world) {
        Integer known = worldIds.get(world);
        if (known != null) {
            return OptionalInt.of(known);
        }
        OptionalInt found = worldRepository.findId(world.value());
        found.ifPresent(id -> worldIds.put(world, id));
        return found;
    }
}
