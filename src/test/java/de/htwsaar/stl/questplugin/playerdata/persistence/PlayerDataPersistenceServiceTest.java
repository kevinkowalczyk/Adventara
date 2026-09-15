package de.htwsaar.stl.questplugin.playerdata.persistence;

import de.htwsaar.stl.questplugin.playerdata.cache.PlayerDataCache;
import de.htwsaar.stl.questplugin.playerdata.cache.PlayerDataCacheImpl;
import de.htwsaar.stl.questplugin.progress.cache.persistence.QuestProgressPersistenceService;
import de.htwsaar.stl.questplugin.skills.infrastructure.cache.persistence.SkillPersistenceService;
import de.htwsaar.stl.questplugin.status.cache.persistence.QuestStatusPersistenceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PlayerDataPersistenceServiceTest {

    private PlayerDataCache playerDataCache;
    private QuestStatusPersistenceService statusPersistenceService;
    private QuestProgressPersistenceService progressPersistenceService;
    private SkillPersistenceService skillPersistenceService;
    private PlayerDataPersistenceService persistenceService;

    @BeforeEach
    void setup() {
        statusPersistenceService = mock(QuestStatusPersistenceService.class);
        progressPersistenceService = mock(QuestProgressPersistenceService.class);
        skillPersistenceService = mock(SkillPersistenceService.class);
        playerDataCache = new PlayerDataCacheImpl();
        persistenceService = new PlayerDataPersistenceServiceImpl(
                statusPersistenceService,
                progressPersistenceService,
                skillPersistenceService,
                playerDataCache
        );
    }

    @Test
    void save_ShouldMarkPlayerClean_WhenDataDoesNotChangeDuringSave() {
        UUID player = UUID.randomUUID();
        playerDataCache.markDirty(player);

        boolean saved = persistenceService.save(player);

        assertThat(saved).isTrue();
        assertThat(playerDataCache.isDirty(player)).isFalse();
    }

    @Test
    @Timeout(10)
    void save_ShouldKeepPlayerDirty_WhenDataChangesConcurrentlyDuringSave() throws Exception {
        UUID player = UUID.randomUUID();
        playerDataCache.markDirty(player);
        CountDownLatch saveStarted = new CountDownLatch(1);
        CountDownLatch continueSave = new CountDownLatch(1);

        doAnswer(invocation -> {
            saveStarted.countDown();
            assertThat(continueSave.await(5, TimeUnit.SECONDS)).isTrue();
            return null;
        }).when(skillPersistenceService).savePlayer(player);

        ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            Future<Boolean> saveResult = executor.submit(() -> persistenceService.save(player));
            assertThat(saveStarted.await(5, TimeUnit.SECONDS)).isTrue();

            playerDataCache.markDirty(player);
            continueSave.countDown();

            assertThat(saveResult.get(5, TimeUnit.SECONDS)).isTrue();
            assertThat(playerDataCache.isDirty(player)).isTrue();
        } finally {
            continueSave.countDown();
            executor.shutdownNow();
            assertThat(executor.awaitTermination(5, TimeUnit.SECONDS)).isTrue();
        }
    }

    @Test
    void save_ShouldReturnFalseAndKeepPlayerDirty_WhenPersistenceFails() {
        UUID player = UUID.randomUUID();
        playerDataCache.markDirty(player);
        doThrow(new IllegalStateException("database unavailable"))
                .when(progressPersistenceService).savePlayer(player);

        boolean saved = persistenceService.save(player);

        assertThat(saved).isFalse();
        assertThat(playerDataCache.isDirty(player)).isTrue();
        verify(skillPersistenceService).savePlayer(player);
        verify(statusPersistenceService, never()).savePlayer(player);
    }

    @Test
    void saveAndRemove_ShouldKeepCachesLoaded_WhenSaveFails() {
        UUID player = UUID.randomUUID();
        playerDataCache.markDirty(player);
        doThrow(new IllegalStateException("database unavailable"))
                .when(skillPersistenceService).savePlayer(player);

        persistenceService.saveAndRemove(player);

        assertThat(playerDataCache.isDirty(player)).isTrue();
        verify(skillPersistenceService, never()).unloadPlayer(player);
        verify(progressPersistenceService, never()).unloadPlayer(player);
        verify(statusPersistenceService, never()).unloadPlayer(player);
    }

    @Test
    void saveDirtyPlayers_ShouldContinueAfterOnePlayerFails() {
        UUID failingPlayer = UUID.randomUUID();
        UUID successfulPlayer = UUID.randomUUID();
        playerDataCache.markDirty(failingPlayer);
        playerDataCache.markDirty(successfulPlayer);
        doAnswer(invocation -> {
            if (failingPlayer.equals(invocation.getArgument(0))) {
                throw new IllegalStateException("database unavailable");
            }
            return null;
        }).when(skillPersistenceService).savePlayer(any(UUID.class));

        persistenceService.saveDirtyPlayers();

        assertThat(playerDataCache.isDirty(failingPlayer)).isTrue();
        assertThat(playerDataCache.isDirty(successfulPlayer)).isFalse();
        verify(statusPersistenceService).savePlayer(successfulPlayer);
    }
}
