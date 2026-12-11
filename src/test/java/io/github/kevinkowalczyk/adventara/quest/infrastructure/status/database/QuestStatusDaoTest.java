package io.github.kevinkowalczyk.adventara.quest.infrastructure.status.database;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.persistence.QuestDefinitionRecord;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.persistence.QuestDefinitionRepository;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseIntegrationTest;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseIntegrationTestConfig;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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
        questStatusDao.insertInitial(player, allQuestIds());

        assertEquals(
                QuestStatus.LOCKED,
                questStatusDao.getQuestStatus(player, quest.id()));

        assertEquals(
                QuestStatus.LOCKED,
                questStatusDao.getQuestStatus(player, quest2.id()));
    }

    @ParameterizedTest
    @EnumSource(QuestStatus.class)
    void shouldUpdateQuestStatus(QuestStatus status) {
        questStatusDao.insertInitial(player, List.of(quest.id()));

        questStatusDao.savePlayer(new PlayerQuestStatuses(player, Map.of(quest.id(), status)));

        assertEquals(
                status,
                questStatusDao.getQuestStatus(player, quest.id()));
    }

    @Test
    void shouldReturnAllQuestStatusesForPlayer() {
        questStatusDao.insertInitial(player, allQuestIds());
        questStatusDao.insertInitial(player2, allQuestIds());

        PlayerQuestStatuses statuses = questStatusDao.getPlayerStatuses(player);

        assertThat(statuses.player()).isEqualTo(player);
        assertThat(statuses.statuses()).containsExactlyInAnyOrderEntriesOf(Map.of(
                quest.id(), QuestStatus.LOCKED,
                quest2.id(), QuestStatus.LOCKED));
    }

    @Test
    void readsForUnknownPlayer_ShouldNotCreatePlayerRow() {
        assertThat(questStatusDao.getPlayerStatuses(player).isEmpty()).isTrue();
        assertThat(questStatusDao.getQuestStatus(player, quest.id())).isNull();
        assertThat(dsl.fetchCount(dsl.selectFrom("players"))).isZero();
    }

    @Test
    void shouldSavePlayerStatuses() {
        Map<QuestId, QuestStatus> expected = Map.of(
                quest.id(), QuestStatus.COMPLETED,
                quest2.id(), QuestStatus.COMPLETED
        );

        questStatusDao.insertInitial(player, allQuestIds());

        questStatusDao.savePlayer(new PlayerQuestStatuses(player, expected));

        Map<QuestId, QuestStatus> actual = questStatusDao.getPlayerStatuses(player).statuses();

        assertThat(actual)
                .containsExactlyInAnyOrderEntriesOf(expected);
    }

    private List<QuestId> allQuestIds() {
        return List.of(quest.id(), quest2.id());
    }

    private Quest createQuest(String id, String name, QuestType type) {
        return Quest.builder()
                .id(QuestId.of(id))
                .name(name)
                .questType(type)
                .build();
    }

    private void createQuestDefinition(Quest quest) {
        questDefinitionRepository.upsert(new QuestDefinitionRecord(
                quest.id(),
                quest.name(),
                quest.questType(),
                quest.deprecated()
        ));
    }
}
