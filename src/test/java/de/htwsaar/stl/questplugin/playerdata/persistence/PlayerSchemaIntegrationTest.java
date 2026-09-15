package de.htwsaar.stl.questplugin.playerdata.persistence;

import de.htwsaar.stl.questplugin.testsupport.DatabaseIntegrationTest;
import de.htwsaar.stl.questplugin.testsupport.DatabaseIntegrationTestConfig;
import de.htwsaar.stl.questplugin.progress.database.QuestProgressDao;
import de.htwsaar.stl.questplugin.progress.milestone.QuestProgressMileStone;
import de.htwsaar.stl.questplugin.progress.model.ProgressSnapshot;
import de.htwsaar.stl.questplugin.quest.enums.QuestType;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillSnapshot;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import de.htwsaar.stl.questplugin.skills.infrastructure.database.SkillsDao;
import de.htwsaar.stl.questplugin.status.database.QuestStatusDao;
import org.flywaydb.core.Flyway;
import org.jooq.Record;
import org.jooq.exception.DataAccessException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ContextConfiguration(classes = DatabaseIntegrationTestConfig.class)
class PlayerSchemaIntegrationTest extends DatabaseIntegrationTest {

    @Autowired
    private PlayerRepository playerRepository;

    @Autowired
    private QuestStatusDao statusDao;

    @Autowired
    private QuestProgressDao progressDao;

    @Autowired
    private SkillsDao skillsDao;

    @Autowired
    private Flyway flyway;

    @Test
    void playerOwnedTables_ShouldReferenceNumericPlayerIdInsteadOfUuidText() {
        assertPlayerReference("questStatus");
        assertPlayerReference("questProgress");
        assertPlayerReference("skills");
    }

    @Test
    void migrations_ShouldValidateWithoutForeignKeyViolations() {
        assertThatCode(flyway::validate).doesNotThrowAnyException();
        assertThat(dsl.fetch("PRAGMA foreign_key_check")).isEmpty();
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

    @Test
    void allPlayerDaos_ShouldShareOneInternalPlayerId() {
        UUID player = UUID.randomUUID();
        Quest quest = new Quest();
        quest.setName("shared-player-id");
        quest.setQuestType(QuestType.FARMING);

        statusDao.insertQuestStatuses(player, Set.of(quest));
        progressDao.saveQuestProgress(
                player,
                quest.getName(),
                new ProgressSnapshot(
                        java.util.Map.of("objective", 3),
                        java.util.Map.of("objective", QuestProgressMileStone.NONE)
                )
        );
        skillsDao.saveSkills(player, Set.of(new SkillSnapshot(2, 40, SkillType.MINING)));

        long playerId = playerRepository.findId(player).orElseThrow();

        assertThat(dsl.fetchCount(dsl.selectFrom("players"))).isEqualTo(1);
        assertThat(playerIdFrom("questStatus")).isEqualTo(playerId);
        assertThat(playerIdFrom("questProgress")).isEqualTo(playerId);
        assertThat(playerIdFrom("skills")).isEqualTo(playerId);
    }

    private void assertPlayerReference(String table) {
        var tableInfo = dsl.fetch("PRAGMA table_info(" + table + ")");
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

        var foreignKeys = dsl.fetch("PRAGMA foreign_key_list(" + table + ")");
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
        Number playerId = (Number) dsl.fetchValue("SELECT player_id FROM " + table);
        return playerId.longValue();
    }
}
