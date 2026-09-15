package de.htwsaar.stl.questplugin.playerdata.persistence;

import de.htwsaar.stl.questplugin.TestConfig;
import org.jooq.DSLContext;
import org.jooq.exception.DataAccessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestConfig.class)
class PlayerSchemaIntegrationTest {

    @Autowired
    private PlayerRepository playerRepository;

    @Autowired
    private DSLContext dsl;

    @BeforeEach
    void setup() {
        dsl.execute("DELETE FROM players");
    }

    @Test
    void playerOwnedTables_ShouldReferenceNumericPlayerIdInsteadOfUuidText() {
        assertPlayerIdColumn("questStatus");
        assertPlayerIdColumn("questProgress");
        assertPlayerIdColumn("skills");
    }

    @Test
    void foreignKeys_ShouldBeEnabledAndRejectOrphanRows() {
        assertThat(dsl.fetchValue("PRAGMA foreign_keys", Integer.class)).isEqualTo(1);

        assertThatThrownBy(() -> dsl.execute(
                "INSERT INTO skills(player_id, skill_type, current_level, current_experience) "
                        + "VALUES (?, ?, ?, ?)",
                Long.MAX_VALUE,
                "MINING",
                1,
                0
        )).isInstanceOf(DataAccessException.class);
    }

    @Test
    void deletingPlayer_ShouldCascadeToAllPlayerOwnedTables() {
        long playerId = playerRepository.getOrCreate(UUID.randomUUID());
        dsl.execute(
                "INSERT INTO questStatus(player_id, quest_name, quest_status, quest_type) "
                        + "VALUES (?, 'quest', 'LOCKED', 'FARMING')",
                playerId
        );
        dsl.execute(
                "INSERT INTO questProgress(player_id, quest_name, objective_title, current_progress, milestone) "
                        + "VALUES (?, 'quest', 'objective', 1, 'NONE')",
                playerId
        );
        dsl.execute(
                "INSERT INTO skills(player_id, skill_type, current_level, current_experience) "
                        + "VALUES (?, 'MINING', 1, 0)",
                playerId
        );

        dsl.execute("DELETE FROM players WHERE id = ?", playerId);

        assertThat(dsl.fetchCount(dsl.selectFrom("questStatus"))).isZero();
        assertThat(dsl.fetchCount(dsl.selectFrom("questProgress"))).isZero();
        assertThat(dsl.fetchCount(dsl.selectFrom("skills"))).isZero();
    }

    private void assertPlayerIdColumn(String table) {
        Set<String> columns = Set.copyOf(
                dsl.fetch("PRAGMA table_info(" + table + ")")
                        .getValues("name", String.class)
        );

        assertThat(columns)
                .contains("player_id")
                .doesNotContain("user_id");
    }
}
