package io.github.kevinkowalczyk.adventara.quest.infrastructure.status.database;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.persistence.QuestDefinitionRecord;
import io.github.kevinkowalczyk.adventara.testsupport.TestDaos;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** DAO test on real SQLite: a fresh, migrated database per test, no Spring. See docs/testing.md. */
class QuestStatusDaoTest {

    @RegisterExtension
    final TestDatabase database = TestDatabase.inMemory();

    private final TestDaos daos = new TestDaos(database);
    private final QuestStatusDaoJooqImpl questStatusDao = daos.questStatuses;

    private final UUID player = UUID.randomUUID();
    private final UUID player2 = UUID.randomUUID();

    private final Quest quest = createQuest("test", "Test", QuestType.FIGHTING);
    private final Quest quest2 = createQuest("test-2", "Test2", QuestType.FARMING);

    @Nested
    class InsertInitial {

        @Test
        void insertsTheLockedStatusForEveryGivenQuest() {
            // Arrange
            createQuestDefinitions();

            // Act
            questStatusDao.insertInitial(player, allQuestIds());

            // Assert
            assertThat(questStatusDao.getQuestStatus(player, quest.id())).isEqualTo(QuestStatus.LOCKED);
            assertThat(questStatusDao.getQuestStatus(player, quest2.id())).isEqualTo(QuestStatus.LOCKED);
        }
    }

    @Nested
    class SavePlayer {

        @ParameterizedTest
        @EnumSource(QuestStatus.class)
        void updatesTheStatusOfAQuestToEveryStatusValue(QuestStatus status) {
            // Arrange
            createQuestDefinitions();
            questStatusDao.insertInitial(player, List.of(quest.id()));

            // Act
            questStatusDao.savePlayer(new PlayerQuestStatuses(player, Map.of(quest.id(), status)));

            // Assert
            assertThat(questStatusDao.getQuestStatus(player, quest.id())).isEqualTo(status);
        }

        @Test
        void storesEveryStatusOfThePlayer() {
            // Arrange
            createQuestDefinitions();
            Map<QuestId, QuestStatus> expected = Map.of(
                    quest.id(), QuestStatus.COMPLETED,
                    quest2.id(), QuestStatus.COMPLETED
            );
            questStatusDao.insertInitial(player, allQuestIds());

            // Act
            questStatusDao.savePlayer(new PlayerQuestStatuses(player, expected));

            // Assert
            Map<QuestId, QuestStatus> actual = questStatusDao.getPlayerStatuses(player).statuses();
            assertThat(actual).containsExactlyInAnyOrderEntriesOf(expected);
        }
    }

    @Nested
    class GetPlayerStatuses {

        @Test
        void returnsAllQuestStatusesOfThePlayerOnly() {
            // Arrange
            createQuestDefinitions();
            questStatusDao.insertInitial(player, allQuestIds());
            questStatusDao.insertInitial(player2, allQuestIds());

            // Act
            PlayerQuestStatuses statuses = questStatusDao.getPlayerStatuses(player);

            // Assert
            assertThat(statuses.player()).isEqualTo(player);
            assertThat(statuses.statuses()).containsExactlyInAnyOrderEntriesOf(Map.of(
                    quest.id(), QuestStatus.LOCKED,
                    quest2.id(), QuestStatus.LOCKED));
        }
    }

    @Nested
    class Reads {

        @Test
        void readsForAnUnknownPlayerDoNotCreateAPlayerRow() {
            // Arrange
            createQuestDefinitions();

            // Act
            boolean noStatuses = questStatusDao.getPlayerStatuses(player).isEmpty();
            QuestStatus status = questStatusDao.getQuestStatus(player, quest.id());

            // Assert
            assertThat(noStatuses).isTrue();
            assertThat(status).isNull();
            assertThat(database.count("players")).isZero();
        }
    }

    private List<QuestId> allQuestIds() {
        return List.of(quest.id(), quest2.id());
    }

    private static Quest createQuest(String id, String name, QuestType type) {
        return Quest.builder()
                .id(QuestId.of(id))
                .name(name)
                .questType(type)
                .build();
    }

    private void createQuestDefinitions() {
        daos.questDefinitions.upsert(definitionOf(quest));
        daos.questDefinitions.upsert(definitionOf(quest2));
    }

    private static QuestDefinitionRecord definitionOf(Quest quest) {
        return new QuestDefinitionRecord(
                quest.id(),
                quest.name(),
                quest.questType(),
                quest.deprecated()
        );
    }
}
