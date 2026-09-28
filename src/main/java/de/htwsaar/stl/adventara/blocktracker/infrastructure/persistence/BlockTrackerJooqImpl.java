package de.htwsaar.stl.adventara.blocktracker.infrastructure.persistence;

import de.htwsaar.stl.adventara.blocktracker.infrastructure.serialization.BlockSetSerializer;
import it.unimi.dsi.fastutil.ints.IntSet;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Table;
import org.springframework.stereotype.Repository;

import java.util.Optional;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Repository
@RequiredArgsConstructor
public class BlockTrackerJooqImpl implements BlockTrackerRepository {

    private static final Table<Record> PLACED_BLOCKS = table("placed_blocks");
    private static final Field<Integer> WORLD_ID = field("world_id", Integer.class);
    private static final Field<Long> CHUNK_KEY = field("chunk_key", Long.class);
    private static final Field<byte[]> BLOCKS = field("blocks", byte[].class);

    private final DSLContext dsl;

    @Override
    public Optional<IntSet> find(int worldId, long chunkKey) {
        return dsl.select(BLOCKS)
                .from(PLACED_BLOCKS)
                .where(WORLD_ID.eq(worldId))
                .and(CHUNK_KEY.eq(chunkKey))
                .fetchOptional(BLOCKS)
                .map(BlockSetSerializer::deserialize);
    }

    @Override
    public void save(int worldId, long chunkKey, IntSet blocks) {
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
    public void delete(int worldId, long chunkKey) {
        dsl.deleteFrom(PLACED_BLOCKS)
                .where(WORLD_ID.eq(worldId))
                .and(CHUNK_KEY.eq(chunkKey))
                .execute();
    }
}