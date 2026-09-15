package de.htwsaar.stl.questplugin.status.database;

import de.htwsaar.stl.questplugin.quest.enums.QuestType;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.status.database.model.QuestStatusSqlRecord;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;
import de.htwsaar.stl.questplugin.testsupport.DatabaseIntegrationTest;
import de.htwsaar.stl.questplugin.testsupport.DatabaseIntegrationTestConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;

import java.util.*;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

@ContextConfiguration(classes = DatabaseIntegrationTestConfig.class)
class QuestStatusDaoTest extends DatabaseIntegrationTest {

    @Autowired
    private QuestStatusDao questStatusDao;

    private UUID player;
    private UUID player2;

    private Quest quest;
    private Quest quest2;

    @BeforeEach
    void setUp() {
        player = UUID.randomUUID();
        player2 = UUID.randomUUID();

        quest = createQuest("Test", QuestType.FIGHTING);
        quest2 = createQuest("Test2", QuestType.FARMING);
    }

    @Test
    void shouldInsertQuestStatuses() {
        questStatusDao.insertQuestStatuses(player, allQuests());

        assertEquals(
                QuestStatus.LOCKED,
                questStatusDao.getQuestStatus(player, quest.getName()));

        assertEquals(
                QuestStatus.LOCKED,
                questStatusDao.getQuestStatus(player, quest2.getName()));
    }

    @ParameterizedTest
    @EnumSource(QuestStatus.class)
    void shouldUpdateQuestStatus(QuestStatus status) {
        questStatusDao.insertQuestStatuses(player, List.of(quest));

        questStatusDao.setQuestStatus(player, quest.getName(), status);

        assertEquals(
                status,
                questStatusDao.getQuestStatus(player, quest.getName()));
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
                quest.getName(),
                QuestStatus.UNLOCKED);

        Set<String> lockedQuests =
                questStatusDao.getQuestWithStatus(player, QuestStatus.LOCKED);

        assertTrue(lockedQuests.contains(quest2.getName()));
        assertFalse(lockedQuests.contains(quest.getName()));
    }

    @Test
    void shouldReturnMissingQuestNames() {
        Set<String> currentQuests = Set.of(
                quest.getName(),
                quest2.getName(),
                "Test3");

        questStatusDao.insertQuestStatuses(player, List.of(quest));

        Set<String> missingQuests =
                questStatusDao.getMissingQuestNames(player, currentQuests);

        assertFalse(missingQuests.contains(quest.getName()));
        assertTrue(missingQuests.contains(quest2.getName()));
        assertTrue(missingQuests.contains("Test3"));
    }

    @Test
    void readsForUnknownPlayer_ShouldNotCreatePlayerRow() {
        assertThat(questStatusDao.getQuestStatuses(player)).isEmpty();
        assertThat(questStatusDao.getQuestStatus(player, quest.getName())).isNull();
        assertThat(questStatusDao.getQuestWithStatus(player, QuestStatus.ACTIVE)).isEmpty();
        assertThat(dsl.fetchCount(dsl.selectFrom("players"))).isZero();
    }

    @Test
    void shouldSavePlayerStatuses() {
        Map<String, QuestStatus> expected = Map.of(
                quest.getName(), QuestStatus.COMPLETED,
                quest2.getName(), QuestStatus.COMPLETED
        );

        questStatusDao.insertQuestStatuses(player, allQuests());

        questStatusDao.savePlayer(player, expected);

        Map<String, QuestStatus> actual = questStatusDao.getQuestStatuses(player)
                .stream()
                .collect(Collectors.toMap(
                        QuestStatusSqlRecord::questName,
                        QuestStatusSqlRecord::questStatus));

        assertThat(actual)
                .containsExactlyInAnyOrderEntriesOf(expected);
    }

    private List<Quest> allQuests() {
        return List.of(quest, quest2);
    }

    private Quest createQuest(String name, QuestType type) {
        Quest quest = new Quest();
        quest.setName(name);
        quest.setQuestType(type);
        return quest;
    }
}
