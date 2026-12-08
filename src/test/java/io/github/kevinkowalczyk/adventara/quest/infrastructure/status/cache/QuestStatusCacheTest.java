package io.github.kevinkowalczyk.adventara.quest.infrastructure.status.cache;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.junit.jupiter.api.Assertions.*;

import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCacheImpl;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class QuestStatusCacheTest {

    private QuestStatusCache cache;

    @BeforeEach
    public void setUp() {
        PlayerDataCache playerDataCache = new PlayerDataCacheImpl();
        cache = new QuestStatusCacheImpl(playerDataCache);
    }

    @Test
    public void testPutAndGet() {
        UUID player = UUID.randomUUID();
        QuestId questName = QuestId.of("TestQuest");
        QuestStatus status = QuestStatus.COMPLETED;

        cache.put(player, questName, status);

        Optional<QuestStatus> result = cache.get(player, questName);
        assertTrue(result.isPresent());
        assertEquals(status, result.get());
    }

    @Test
    public void testPutAndGetNonExistingPlayer() {
        UUID player = UUID.randomUUID();
        QuestId questName = QuestId.of("TestQuest");
        QuestStatus status = QuestStatus.COMPLETED;

        cache.put(player, questName, status);

        Optional<QuestStatus> result = cache.get(UUID.randomUUID(), questName);
        assertFalse(result.isPresent());
    }

    @Test
    public void testPutAllAndGetAll() {
        UUID player = UUID.randomUUID();
        Map<QuestId, QuestStatus> statusMap = Map.of(QuestId.of("Quest1"), QuestStatus.COMPLETED, QuestId.of("Quest2"), QuestStatus.LOCKED);

        cache.putAll(player, statusMap);

        Map<QuestId, QuestStatus> result = cache.getAll(player);
        assertEquals(statusMap.size(), result.size());
        assertEquals(statusMap.get(QuestId.of("Quest1")), result.get(QuestId.of("Quest1")));
        assertEquals(statusMap.get(QuestId.of("Quest2")), result.get(QuestId.of("Quest2")));
    }

    @Test
    public void testRemove() {
        UUID player = UUID.randomUUID();
        QuestId questName = QuestId.of("TestQuest");
        QuestStatus status = QuestStatus.COMPLETED;

        cache.put(player, questName, status);
        Map<QuestId, QuestStatus> removed = cache.remove(player);

        assertEquals(1, removed.size());
        assertTrue(removed.containsKey(questName));
        assertFalse(cache.get(player, questName).isPresent());
    }

    @Test
    public void testEmpty() {
        UUID player = UUID.randomUUID();
        QuestId questName = QuestId.of("TestQuest");
        QuestStatus status = QuestStatus.COMPLETED;

        cache.put(player, questName, status);
        cache.empty();

        assertFalse(cache.get(player, questName).isPresent());
    }

    @Test
    public void testGetNonExisting() {
        UUID player = UUID.randomUUID();
        Optional<QuestStatus> result = cache.get(player, QuestId.of("NonExistingQuest"));
        assertFalse(result.isPresent());
    }

    @Test
    public void testGetAllCached() {
        UUID player1 = UUID.randomUUID();
        UUID player2 = UUID.randomUUID();
        QuestId questName1 = QuestId.of("QuestA");
        QuestId questName2 = QuestId.of("QuestB");
        QuestStatus status1 = QuestStatus.COMPLETED;
        QuestStatus status2 = QuestStatus.LOCKED;

        cache.put(player1, questName1, status1);
        cache.put(player2, questName2, status2);

        Map<UUID, Map<QuestId, QuestStatus>> allCached = cache.getAllCached();

        assertEquals(2, allCached.size());
        assertTrue(allCached.containsKey(player1));
        assertTrue(allCached.containsKey(player2));

        assertEquals(status1, allCached.get(player1).get(questName1));
        assertEquals(status2, allCached.get(player2).get(questName2));
    }
}
