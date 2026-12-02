package io.github.kevinkowalczyk.adventara.playerdata.persistence;

import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Table;
import org.springframework.stereotype.Repository;

import java.util.Objects;
import java.util.OptionalLong;
import java.util.UUID;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Repository
@RequiredArgsConstructor
public class PlayerRepositoryJooqImpl implements PlayerRepository {

    private static final Table<Record> PLAYERS = table("players");
    private static final Field<Long> ID = field("id", Long.class);
    private static final Field<String> UUID_VALUE = field("uuid", String.class);

    private final DSLContext dsl;

    @Override
    public OptionalLong findId(UUID player) {
        Objects.requireNonNull(player, "player");

        Long id = dsl.select(ID)
                .from(PLAYERS)
                .where(UUID_VALUE.eq(player.toString()))
                .fetchOne(ID);

        return id == null ? OptionalLong.empty() : OptionalLong.of(id);
    }

    @Override
    public long getOrCreate(UUID player) {
        Objects.requireNonNull(player, "player");

        dsl.insertInto(PLAYERS, UUID_VALUE)
                .values(player.toString())
                .onConflict(UUID_VALUE)
                .doNothing()
                .execute();

        return findId(player).orElseThrow(() ->
                new IllegalStateException("Player row was not created for " + player));
    }
}
