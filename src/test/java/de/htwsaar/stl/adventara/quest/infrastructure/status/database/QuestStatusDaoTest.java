package de.htwsaar.stl.adventara.quest.infrastructure.status.database;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.infrastructure.persistence.QuestDefinitionRecord;
import de.htwsaar.stl.adventara.quest.infrastructure.persistence.QuestDefinitionRepository;
import de.htwsaar.stl.adventara.quest.infrastructure.status.database.model.QuestStatusSqlRecord;
import de.htwsaar.stl.adventara.testsupport.DatabaseIntegrationTest;
import de.htwsaar.stl.adventara.testsupport.DatabaseIntegrationTestConfig;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;

@ContextConfiguration(classes = DatabaseIntegrationTestConfig.class)
class QuestStatusDaoTest extends DatabaseIntegrationTest {

    @Autowired
    private QuestStatusDao questStatusDao;

    @Autowired
    private QuestDefinitionRepository questDefinitionRepository;

    private UUID player;
    private UUID player2;

    private Quest quest;
    private Quest quest2;

    @BeforeEach
    void setUp() {
        player = UUID.randomUUID();
        player2 = UUID.randomUUID();

        quest = createQuest("test", "Test", QuestType.FIGHTING);
        quest2 = createQuest("test-2", "Test2", QuestType.FARMING);

        createQuestDefinition(quest);
        createQuestDefinition(quest2);
    }

    @Test
    void shouldInsertQuestStatuses() {
        questStatusDao.insertInitial(player, allQuestKeys());

        assertEquals(
                QuestStatus.LOCKED,
                questStatusDao.getQuestStatus(player, quest.getId()));

        assertEquals(
                QuestStatus.LOCKED,
                questStatusDao.getQuestStatus(player, quest2.getId()));
    }

    @ParameterizedTest
    @EnumSource(QuestStatus.class)
    void shouldUpdateQuestStatus(QuestStatus status) {
        questStatusDao.insertInitial(player, List.of(quest.getId()));

        questStatusDao.savePlayer(player, Map.of(quest.getId(), status));

        assertEquals(
                status,
                questStatusDao.getQuestStatus(player, quest.getId()));
    }

    @Test
    void shouldReturnAllQuestStatusesForPlayer() {
        questStatusDao.insertInitial(player, allQuestKeys());
        questStatusDao.insertInitial(player2, allQuestKeys());

        Set<QuestStatusSqlRecord> statuses = questStatusDao.getQuestStatuses(player);

        assertEquals(2, statuses.size());
        assertThat(statuses)
                .extracting(QuestStatusSqlRecord::questType)
                .containsExactlyInAnyOrder(QuestType.FIGHTING, QuestType.FARMING);
    }

    @Test
    void readsForUnknownPlayer_ShouldNotCreatePlayerRow() {
        assertThat(questStatusDao.getQuestStatuses(player)).isEmpty();
        assertThat(questStatusDao.getQuestStatus(player, quest.getId())).isNull();
        assertThat(dsl.fetchCount(dsl.selectFrom("players"))).isZero();
    }

    @Test
    void shouldSavePlayerStatuses() {
        Map<String, QuestStatus> expected = Map.of(
                quest.getId(), QuestStatus.COMPLETED,
                quest2.getId(), QuestStatus.COMPLETED
        );

        questStatusDao.insertInitial(player, allQuestKeys());

        questStatusDao.savePlayer(player, expected);

        Map<String, QuestStatus> actual = questStatusDao.getQuestStatuses(player)
                .stream()
                .collect(Collectors.toMap(
                        QuestStatusSqlRecord::questKey,
                        QuestStatusSqlRecord::questStatus));

        assertThat(actual)
                .containsExactlyInAnyOrderEntriesOf(expected);
    }

    private List<String> allQuestKeys() {
        return List.of(quest.getId(), quest2.getId());
    }

    private Quest createQuest(String id, String name, QuestType type) {
        Quest quest = new Quest();
        quest.setId(id);
        quest.setName(name);
        quest.setQuestType(type);
        return quest;
    }

    private void createQuestDefinition(Quest quest) {
        questDefinitionRepository.upsert(new QuestDefinitionRecord(
                quest.getId(),
                quest.getName(),
                quest.getQuestType(),
                quest.isDeprecated()
        ));
    }
}
