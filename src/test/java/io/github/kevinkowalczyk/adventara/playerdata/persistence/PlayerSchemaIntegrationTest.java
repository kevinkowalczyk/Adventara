package io.github.kevinkowalczyk.adventara.playerdata.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.ProgressSnapshot;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.persistence.QuestDefinitionRecord;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.persistence.QuestDefinitionRepository;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.database.QuestProgressDao;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.database.QuestStatusDao;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillSnapshot;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.database.SkillsDao;
import io.github.kevinkowalczyk.adventara.testsupport.TestDaos;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.jooq.Record;
import org.jooq.exception.DataAccessException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class PlayerSchemaIntegrationTest {

    @RegisterExtension
    final TestDatabase database = TestDatabase.inMemory();

    private final TestDaos daos = new TestDaos(database);
    private final PlayerRepository playerRepository = daos.players;
    private final QuestStatusDao statusDao = daos.questStatuses;
    private final QuestDefinitionRepository questDefinitionRepository = daos.questDefinitions;
    private final QuestProgressDao progressDao = daos.questProgress;
    private final SkillsDao skillsDao = daos.skills;

    @Nested
    class PlayerOwnedTables {

        @Test
        void referenceTheNumericPlayerIdInsteadOfUuidText() {
            // Act & Assert
            assertPlayerReference("quest_status");
            assertPlayerReference("quest_progress");
            assertPlayerReference("skills");
        }
    }

    @Nested
    class Migrations {

        @Test
        void validateWithoutForeignKeyViolations() {
            // Arrange
            Flyway flyway = Flyway.configure()
                    .dataSource(database.dataSource())
                    .locations("classpath:db/migration")
                    .load();

            // Act & Assert
            assertThatCode(flyway::validate).doesNotThrowAnyException();
            assertThat(database.dsl().fetch("PRAGMA foreign_key_check")).isEmpty();
        }
    }

    @Nested
    class ForeignKeys {

        @Test
        void areEnabledAndRejectOrphanRows() {
            // Assert
            assertThat(database.dsl().fetchValue("PRAGMA foreign_keys", Integer.class)).isEqualTo(1);
            assertThatThrownBy(() -> database.dsl().execute(
                    "INSERT INTO skills(player_id, skill_type, current_level, current_experience) "
                            + "VALUES (?, ?, ?, ?)",
                    Long.MAX_VALUE,
                    "MINING",
                    1,
                    0
            )).isInstanceOf(DataAccessException.class);
        }
    }

    @Nested
    class DeletingPlayer {

        @Test
        void cascadesToAllPlayerOwnedTables() {
            // Arrange
            long playerId = playerRepository.getOrCreate(UUID.randomUUID());
            long questDefinitionId = createQuestDefinition(QuestId.of("cascade-quest"));
            database.dsl().execute(
                    "INSERT INTO quest_status(player_id, quest_definition_id, quest_status) "
                            + "VALUES (?, ?, 'LOCKED')",
                    playerId,
                    questDefinitionId
            );
            database.dsl().execute(
                    "INSERT INTO quest_progress(player_id, quest_definition_id, objective_key, current_progress, milestone) "
                            + "VALUES (?, ?, 'objective', 1, 'NONE')",
                    playerId,
                    questDefinitionId
            );
            database.dsl().execute(
                    "INSERT INTO skills(player_id, skill_type, current_level, current_experience) "
                            + "VALUES (?, 'MINING', 1, 0)",
                    playerId
            );

            // Act
            database.dsl().execute("DELETE FROM players WHERE id = ?", playerId);

            // Assert
            assertThat(database.count("quest_status")).isZero();
            assertThat(database.count("quest_progress")).isZero();
            assertThat(database.count("skills")).isZero();
        }
    }

    @Nested
    class SharedPlayerId {

        @Test
        void allPlayerDaosShareOneInternalPlayerId() {
            // Arrange
            UUID player = UUID.randomUUID();
            Quest quest = Quest.builder()
                    .id(QuestId.of("shared-player-id"))
                    .name("shared-player-id")
                    .questType(QuestType.FARMING)
                    .build();
            createQuestDefinition(quest.id());

            // Act
            statusDao.insertInitial(player, Set.of(quest.id()));
            progressDao.saveQuestProgress(
                    player,
                    quest.id(),
                    new ProgressSnapshot(
                            Map.of(ObjectiveKey.of("objective"), 3),
                            Map.of(ObjectiveKey.of("objective"), QuestProgressMileStone.NONE)
                    )
            );
            skillsDao.saveSkills(player, Set.of(new SkillSnapshot(2, 40, SkillType.MINING)));

            // Assert
            long playerId = playerRepository.findId(player).orElseThrow();
            assertThat(database.count("players")).isEqualTo(1);
            assertThat(playerIdFrom("quest_status")).isEqualTo(playerId);
            assertThat(playerIdFrom("quest_progress")).isEqualTo(playerId);
            assertThat(playerIdFrom("skills")).isEqualTo(playerId);
        }
    }

    private void assertPlayerReference(String table) {
        var tableInfo = database.dsl().fetch("PRAGMA table_info(" + table + ")");
        Set<String> columns = Set.copyOf(tableInfo.getValues("name", String.class));

        assertThat(columns)
                .contains("player_id")
                .doesNotContain("user_id");

        Record playerId = tableInfo.stream()
                .filter(column -> "player_id".equals(column.get("name", String.class)))
                .findFirst()
                .orElseThrow();
        assertThat(playerId.get("type", String.class)).isEqualToIgnoringCase("INTEGER");
        assertThat(playerId.get("notnull", Integer.class)).isEqualTo(1);
        assertThat(playerId.get("pk", Integer.class)).isPositive();

        var foreignKeys = database.dsl().fetch("PRAGMA foreign_key_list(" + table + ")");
        Record foreignKey = foreignKeys.stream()
                .filter(key -> "player_id".equals(key.get("from", String.class)))
                .findFirst()
                .orElseThrow();
        assertThat(foreignKey.get("table", String.class)).isEqualTo("players");
        assertThat(foreignKey.get("from", String.class)).isEqualTo("player_id");
        assertThat(foreignKey.get("to", String.class)).isEqualTo("id");
        assertThat(foreignKey.get("on_delete", String.class)).isEqualToIgnoringCase("CASCADE");
    }

    private long playerIdFrom(String table) {
        Number playerId = (Number) database.dsl().fetchValue("SELECT player_id FROM " + table);
        return playerId.longValue();
    }

    private long createQuestDefinition(QuestId questId) {
        return questDefinitionRepository.upsert(new QuestDefinitionRecord(
                        questId,
                        questId.value(),
                        QuestType.FARMING,
                        false
                ))
                .orElseThrow();
    }
}
