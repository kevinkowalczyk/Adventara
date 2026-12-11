package io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Table;
import org.springframework.stereotype.Repository;

import java.util.OptionalInt;
import java.util.UUID;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Repository
@RequiredArgsConstructor
public class WorldRepositoryJooqImpl implements WorldRepository {

    private static final Table<Record> WORLDS = table("worlds");
    private static final Field<Integer> ID = field("id", Integer.class);
    private static final Field<UUID> UUID_FIELD = field("uuid", String.class).convert(UUID.class, UUID::fromString, UUID::toString);

    private final DSLContext dsl;

    @Override
    public OptionalInt findId(WorldId worldId) {
        Integer id = dsl.select(ID)
                .from(WORLDS)
                .where(UUID_FIELD.eq(worldId.value()))
                .fetchOne(ID);

        return id == null ? OptionalInt.empty() : OptionalInt.of(id);
    }

    @Override
    public synchronized int getOrCreate(WorldId worldId) {
        dsl.insertInto(WORLDS)
                .set(UUID_FIELD, worldId.value())
                .onConflict(UUID_FIELD)
                .doNothing()
                .execute();

        return findId(worldId).orElseThrow(() ->
                new IllegalStateException("World exists but could not retrieve ID: " + worldId));
    }
}
