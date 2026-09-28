package de.htwsaar.stl.adventara.quest.infrastructure.status.database;

import de.htwsaar.stl.adventara.quest.domain.enums.QuestType;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.infrastructure.persistence.QuestDefinitionRecord;
import de.htwsaar.stl.adventara.quest.infrastructure.persistence.QuestDefinitionRepository;
import de.htwsaar.stl.adventara.quest.infrastructure.status.database.model.QuestStatusSqlRecord;
import de.htwsaar.stl.adventara.testsupport.DatabaseIntegrationTest;
import de.htwsaar.stl.adventara.testsupport.DatabaseIntegrationTestConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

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
        questStatusDao.insertQuestStatuses(player, allQuests());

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
        questStatusDao.insertQuestStatuses(player, List.of(quest));

        questStatusDao.setQuestStatus(player, quest.getId(), status);

        assertEquals(
                status,
                questStatusDao.getQuestStatus(player, quest.getId()));
    }

    @Test
    void shouldReturnAllQuestStatusesForPlayer() {
        questStatusDao.insertQuestStatuses(player, allQuests());
        questStatusDao.insertQuestStatuses(player2, allQuests());

        Set<QuestStatusSqlRecord> statuses = questStatusDao.getQuestStatuses(player);

        assertEquals(2, statuses.size());
        assertThat(statuses)
                .extracting(QuestStatusSqlRecord::questType)
                .containsExactlyInAnyOrder(QuestType.FIGHTING, QuestType.FARMING);
    }

    @Test
    void shouldReturnQuestsWithGivenStatus() {
        questStatusDao.insertQuestStatuses(player, allQuests());

        questStatusDao.setQuestStatus(
                player,
                quest.getId(),
                QuestStatus.UNLOCKED);

        Set<String> lockedQuests =
                questStatusDao.getQuestWithStatus(player, QuestStatus.LOCKED);

        assertTrue(lockedQuests.contains(quest2.getId()));
        assertFalse(lockedQuests.contains(quest.getId()));
    }

    @Test
    void shouldReturnMissingQuestNames() {
        Set<String> currentQuests = Set.of(
                quest.getId(),
                quest2.getId(),
                "test-3");

        questStatusDao.insertQuestStatuses(player, List.of(quest));

        Set<String> missingQuests =
                questStatusDao.getMissingQuestKeys(player, currentQuests);

        assertFalse(missingQuests.contains(quest.getId()));
        assertTrue(missingQuests.contains(quest2.getId()));
        assertTrue(missingQuests.contains("test-3"));
    }

    @Test
    void getMissingQuestKeys_ShouldReturnAllCandidatesForUnknownPlayer() {
        // Arrange
        Set<String> candidateQuestKeys = Set.of(quest.getId(), quest2.getId());

        // Act
        Set<String> missingQuestKeys = questStatusDao.getMissingQuestKeys(player, candidateQuestKeys);

        // Assert
        assertThat(missingQuestKeys)
                .as("a player without saved statuses should be missing every candidate quest")
                .containsExactlyInAnyOrderElementsOf(candidateQuestKeys);
        assertThat(dsl.fetchCount(dsl.selectFrom("players")))
                .as("checking missing quests should not create a player row")
                .isZero();
    }

    @Test
    void readsForUnknownPlayer_ShouldNotCreatePlayerRow() {
        assertThat(questStatusDao.getQuestStatuses(player)).isEmpty();
        assertThat(questStatusDao.getQuestStatus(player, quest.getId())).isNull();
        assertThat(questStatusDao.getQuestWithStatus(player, QuestStatus.ACTIVE)).isEmpty();
        assertThat(dsl.fetchCount(dsl.selectFrom("players"))).isZero();
    }

    @Test
    void shouldSavePlayerStatuses() {
        Map<String, QuestStatus> expected = Map.of(
                quest.getId(), QuestStatus.COMPLETED,
                quest2.getId(), QuestStatus.COMPLETED
        );

        questStatusDao.insertQuestStatuses(player, allQuests());

        questStatusDao.savePlayer(player, expected);

        Map<String, QuestStatus> actual = questStatusDao.getQuestStatuses(player)
                .stream()
                .collect(Collectors.toMap(
                        QuestStatusSqlRecord::questKey,
                        QuestStatusSqlRecord::questStatus));

        assertThat(actual)
                .containsExactlyInAnyOrderEntriesOf(expected);
    }

    private List<Quest> allQuests() {
        return List.of(quest, quest2);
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
