package de.htwsaar.stl.questplugin.playerdata.persistence;

import de.htwsaar.stl.questplugin.campaign.infrastructure.cache.persistence.CampaignPersistenceService;
import de.htwsaar.stl.questplugin.exploration.infrastructure.cache.persistence.PlayerDiscoveryPersistenceService;
import de.htwsaar.stl.questplugin.playerdata.cache.PlayerDataCache;
import de.htwsaar.stl.questplugin.playerdata.cache.PlayerDataCacheImpl;
import de.htwsaar.stl.questplugin.playerdata.lifecycle.PlayerLoadCoordinator;
import de.htwsaar.stl.questplugin.progress.cache.persistence.QuestProgressPersistenceService;
import de.htwsaar.stl.questplugin.skills.infrastructure.cache.persistence.SkillPersistenceService;
import de.htwsaar.stl.questplugin.status.cache.persistence.QuestStatusPersistenceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PlayerDataPersistenceServiceTest {

    private PlayerDataCache playerDataCache;
    private QuestStatusPersistenceService statusPersistenceService;
    private QuestProgressPersistenceService progressPersistenceService;
    private SkillPersistenceService skillPersistenceService;
    private CampaignPersistenceService campaignPersistenceService;
    private PlayerDiscoveryPersistenceService discoveryPersistenceService;
    private PlayerDataPersistenceService persistenceService;
    private PlayerLoadCoordinator loadCoordinator;

    @BeforeEach
    void setup() {
        statusPersistenceService = mock(QuestStatusPersistenceService.class);
        progressPersistenceService = mock(QuestProgressPersistenceService.class);
        skillPersistenceService = mock(SkillPersistenceService.class);
        campaignPersistenceService = mock(CampaignPersistenceService.class);
        discoveryPersistenceService = mock(PlayerDiscoveryPersistenceService.class);
        when(discoveryPersistenceService.prepareLoad(any(UUID.class)))
                .thenReturn(CompletableFuture.completedFuture(() -> { }));
        loadCoordinator = new PlayerLoadCoordinator();
        playerDataCache = new PlayerDataCacheImpl();
        persistenceService = new PlayerDataPersistenceServiceImpl(
                loadCoordinator,
                statusPersistenceService,
                progressPersistenceService,
                skillPersistenceService,
                campaignPersistenceService,
                discoveryPersistenceService,
                playerDataCache,
                Runnable::run
        );
    }

    @Test
    void save_ShouldMarkPlayerClean_WhenDataDoesNotChangeDuringSave() {
        UUID player = UUID.randomUUID();
        playerDataCache.markDirty(player);

        boolean saved = persistenceService.save(player).join();

        assertThat(saved).isTrue();
        assertThat(playerDataCache.isDirty(player)).isFalse();
        verify(campaignPersistenceService).savePlayer(player);
        verify(discoveryPersistenceService).savePlayer(player);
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
            Future<Boolean> saveResult = executor.submit(() -> persistenceService.save(player).join());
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

        boolean saved = persistenceService.save(player).join();

        assertThat(saved).isFalse();
        assertThat(playerDataCache.isDirty(player)).isTrue();
        verify(skillPersistenceService).savePlayer(player);
        verify(statusPersistenceService, never()).savePlayer(player);
        verify(campaignPersistenceService, never()).savePlayer(player);
        verify(discoveryPersistenceService, never()).savePlayer(player);
    }

    @Test
    void save_ShouldKeepPlayerDirty_WhenCampaignPersistenceFails() {
        UUID player = UUID.randomUUID();
        playerDataCache.markDirty(player);
        doThrow(new IllegalStateException("database unavailable"))
                .when(campaignPersistenceService).savePlayer(player);

        boolean saved = persistenceService.save(player).join();

        assertThat(saved).isFalse();
        assertThat(playerDataCache.isDirty(player)).isTrue();
        verify(discoveryPersistenceService, never()).savePlayer(player);
    }

    @Test
    void saveAndRemove_ShouldKeepCachesLoaded_WhenSaveFails() {
        UUID player = UUID.randomUUID();
        playerDataCache.markDirty(player);
        loadCoordinator.beginSession(player);
        doThrow(new IllegalStateException("database unavailable"))
                .when(skillPersistenceService).savePlayer(player);

        assertThatThrownBy(() -> persistenceService.saveAndRemove(player).join())
                .isInstanceOf(CompletionException.class);

        assertThat(playerDataCache.isDirty(player)).isTrue();
        verify(skillPersistenceService).savePlayer(player);
        verify(skillPersistenceService, never()).unloadPlayer(player);
        verify(progressPersistenceService, never()).unloadPlayer(player);
        verify(statusPersistenceService, never()).unloadPlayer(player);
        verify(campaignPersistenceService, never()).unloadPlayer(player);
        verify(discoveryPersistenceService, never()).unloadPlayer(player);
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

        persistenceService.saveDirtyPlayers().join();

        assertThat(playerDataCache.isDirty(failingPlayer)).isTrue();
        assertThat(playerDataCache.isDirty(successfulPlayer)).isFalse();
        verify(statusPersistenceService).savePlayer(successfulPlayer);
    }

    @Test
    void load_ShouldApplyOnlyNewestPreparedData() {
        UUID player = UUID.randomUUID();
        PreparedPlayerDataLoad oldStatus = mock(PreparedPlayerDataLoad.class);
        PreparedPlayerDataLoad oldSkills = mock(PreparedPlayerDataLoad.class);
        PreparedPlayerDataLoad oldProgress = mock(PreparedPlayerDataLoad.class);
        PreparedPlayerDataLoad newStatus = mock(PreparedPlayerDataLoad.class);
        PreparedPlayerDataLoad newSkills = mock(PreparedPlayerDataLoad.class);
        PreparedPlayerDataLoad newProgress = mock(PreparedPlayerDataLoad.class);
        PreparedPlayerDataLoad oldCampaigns = mock(PreparedPlayerDataLoad.class);
        PreparedPlayerDataLoad newCampaigns = mock(PreparedPlayerDataLoad.class);
        PreparedPlayerDataLoad oldDiscoveries = mock(PreparedPlayerDataLoad.class);
        PreparedPlayerDataLoad newDiscoveries = mock(PreparedPlayerDataLoad.class);
        CompletableFuture<PreparedPlayerDataLoad> oldStatusFuture = new CompletableFuture<>();
        CompletableFuture<PreparedPlayerDataLoad> oldSkillsFuture = new CompletableFuture<>();
        CompletableFuture<PreparedPlayerDataLoad> oldProgressFuture = new CompletableFuture<>();
        CompletableFuture<PreparedPlayerDataLoad> oldCampaignsFuture = new CompletableFuture<>();
        CompletableFuture<PreparedPlayerDataLoad> oldDiscoveriesFuture = new CompletableFuture<>();

        when(statusPersistenceService.prepareLoad(player))
                .thenReturn(oldStatusFuture, CompletableFuture.completedFuture(newStatus));
        when(skillPersistenceService.prepareLoad(player))
                .thenReturn(oldSkillsFuture, CompletableFuture.completedFuture(newSkills));
        when(progressPersistenceService.prepareLoad(player))
                .thenReturn(oldProgressFuture, CompletableFuture.completedFuture(newProgress));
        when(campaignPersistenceService.prepareLoad(player))
                .thenReturn(oldCampaignsFuture, CompletableFuture.completedFuture(newCampaigns));
        when(discoveryPersistenceService.prepareLoad(player))
                .thenReturn(oldDiscoveriesFuture, CompletableFuture.completedFuture(newDiscoveries));

        CompletableFuture<?> oldLoad = persistenceService.load(player);
        CompletableFuture<?> newLoad = persistenceService.load(player);
        oldStatusFuture.complete(oldStatus);
        oldSkillsFuture.complete(oldSkills);
        oldProgressFuture.complete(oldProgress);
        oldCampaignsFuture.complete(oldCampaigns);
        oldDiscoveriesFuture.complete(oldDiscoveries);

        oldLoad.join();
        newLoad.join();

        verify(oldStatus, never()).apply();
        verify(oldSkills, never()).apply();
        verify(oldProgress, never()).apply();
        verify(oldCampaigns, never()).apply();
        verify(oldDiscoveries, never()).apply();
        verify(newStatus).apply();
        verify(newSkills).apply();
        verify(newProgress).apply();
        verify(newCampaigns).apply();
        verify(newDiscoveries).apply();
    }

    @Test
    void saveAndRemove_ShouldCompleteAfterQueuedAutosave() {
        UUID player = UUID.randomUUID();
        QueuedExecutor executor = new QueuedExecutor();
        persistenceService = new PlayerDataPersistenceServiceImpl(
                loadCoordinator,
                statusPersistenceService,
                progressPersistenceService,
                skillPersistenceService,
                campaignPersistenceService,
                discoveryPersistenceService,
                playerDataCache,
                executor
        );
        loadCoordinator.beginSession(player);
        playerDataCache.markDirty(player);

        CompletableFuture<Boolean> autosave = persistenceService.save(player);
        CompletableFuture<Void> unload = persistenceService.saveAndRemove(player);

        assertThat(executor.size()).isOne();
        verify(skillPersistenceService, never()).unloadPlayer(player);

        executor.runNext();
        assertThat(autosave.join()).isTrue();
        assertThat(executor.size()).isOne();
        assertThat(unload.isDone()).isFalse();
        verify(skillPersistenceService).unloadPlayer(player);
        verify(campaignPersistenceService).unloadPlayer(player);
        verify(discoveryPersistenceService).unloadPlayer(player);

        executor.runNext();
        unload.join();

        verify(skillPersistenceService).savePlayer(player);
        assertThat(playerDataCache.isDirty(player)).isFalse();
    }

    @Test
    void save_ShouldNotRunInlineOnCallingThread() {
        UUID player = UUID.randomUUID();
        QueuedExecutor executor = new QueuedExecutor();
        persistenceService = new PlayerDataPersistenceServiceImpl(
                loadCoordinator,
                statusPersistenceService,
                progressPersistenceService,
                skillPersistenceService,
                campaignPersistenceService,
                discoveryPersistenceService,
                playerDataCache,
                executor
        );
        playerDataCache.markDirty(player);

        CompletableFuture<Boolean> save = persistenceService.save(player);

        verify(skillPersistenceService, never()).savePlayer(player);
        executor.runNext();
        assertThat(save.join()).isTrue();
        verify(skillPersistenceService).savePlayer(player);
    }

    @Test
    void saveAndRemove_ShouldSaveButNotRemove_WhenPlayerRejoins() {
        UUID player = UUID.randomUUID();
        QueuedExecutor executor = new QueuedExecutor();
        persistenceService = new PlayerDataPersistenceServiceImpl(
                loadCoordinator,
                statusPersistenceService,
                progressPersistenceService,
                skillPersistenceService,
                campaignPersistenceService,
                discoveryPersistenceService,
                playerDataCache,
                executor
        );
        loadCoordinator.beginSession(player);
        playerDataCache.markDirty(player);

        CompletableFuture<Void> unload = persistenceService.saveAndRemove(player);
        loadCoordinator.beginSession(player);
        executor.runNext();
        unload.join();

        verify(skillPersistenceService).savePlayer(player);
        verify(skillPersistenceService, never()).unloadPlayer(player);
        verify(campaignPersistenceService, never()).unloadPlayer(player);
        verify(discoveryPersistenceService, never()).unloadPlayer(player);
        assertThat(playerDataCache.isDirty(player)).isFalse();
    }

    @Test
    void autosave_ShouldRemoveOfflineCache_AfterFailedUnloadIsRetriedSuccessfully() {
        UUID player = UUID.randomUUID();
        loadCoordinator.beginSession(player);
        playerDataCache.markDirty(player);
        doThrow(new IllegalStateException("database unavailable"))
                .doNothing()
                .when(skillPersistenceService).savePlayer(player);

        assertThatThrownBy(() -> persistenceService.saveAndRemove(player).join())
                .isInstanceOf(CompletionException.class);
        assertThat(playerDataCache.isDirty(player)).isTrue();

        assertThat(persistenceService.save(player).join()).isTrue();

        assertThat(playerDataCache.isDirty(player)).isFalse();
        verify(skillPersistenceService).unloadPlayer(player);
        verify(progressPersistenceService).unloadPlayer(player);
        verify(statusPersistenceService).unloadPlayer(player);
        verify(campaignPersistenceService).unloadPlayer(player);
        verify(discoveryPersistenceService).unloadPlayer(player);
    }

    private static final class QueuedExecutor implements Executor {
        private final Queue<Runnable> tasks = new ArrayDeque<>();

        @Override
        public void execute(Runnable command) {
            tasks.add(command);
        }

        int size() {
            return tasks.size();
        }

        void runNext() {
            tasks.remove().run();
        }
    }
}
