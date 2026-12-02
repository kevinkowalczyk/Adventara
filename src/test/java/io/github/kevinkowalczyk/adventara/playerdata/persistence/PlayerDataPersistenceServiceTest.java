package io.github.kevinkowalczyk.adventara.playerdata.persistence;

import io.github.kevinkowalczyk.adventara.achievement.infrastructure.cache.persistence.AchievementPersistenceService;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.cache.persistence.CampaignPersistenceService;
import io.github.kevinkowalczyk.adventara.exploration.infrastructure.cache.persistence.PlayerDiscoveryPersistenceService;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.persistence.EncounterPersistenceService;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCacheImpl;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataLoadResult;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataPersistenceService;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataPersistenceServiceImpl;
import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadiness;
import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState;
import io.github.kevinkowalczyk.adventara.testsupport.EncounterTestSupport;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.cache.persistence.QuestProgressPersistenceService;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.cache.persistence.QuestStatusPersistenceService;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.persistence.SkillPersistenceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PlayerDataPersistenceServiceTest {

    private AchievementPersistenceService achievementPersistenceService;
    private EncounterPersistenceService encounterPersistenceService;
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
        achievementPersistenceService = mock(AchievementPersistenceService.class);
        when(achievementPersistenceService.prepareLoad(any(UUID.class)))
                .thenReturn(CompletableFuture.completedFuture(() -> { }));
        encounterPersistenceService = mock(EncounterPersistenceService.class);
        when(encounterPersistenceService.prepareLoad(any(UUID.class)))
                .thenReturn(CompletableFuture.completedFuture(() -> { }));
        loadCoordinator = new PlayerLoadCoordinator();
        playerDataCache = new PlayerDataCacheImpl();
        persistenceService = new PlayerDataPersistenceServiceImpl(
                loadCoordinator,
                List.of(skillPersistenceService, progressPersistenceService, statusPersistenceService,
                        campaignPersistenceService, discoveryPersistenceService,
                        achievementPersistenceService, encounterPersistenceService),
                EncounterTestSupport.noActiveEncounters(),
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
        verify(achievementPersistenceService).savePlayer(player);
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
        PreparedPlayerDataLoad oldAchievements = mock(PreparedPlayerDataLoad.class);
        PreparedPlayerDataLoad newAchievements = mock(PreparedPlayerDataLoad.class);
        when(achievementPersistenceService.prepareLoad(player))
                .thenReturn(CompletableFuture.completedFuture(oldAchievements), CompletableFuture.completedFuture(newAchievements));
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

        verify(oldAchievements, never()).apply();
        verify(newAchievements).apply();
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
    void load_ShouldMarkReadinessFailed_WhenDatabasePreparationFails() {
        // Arrange
        UUID player = UUID.randomUUID();
        when(statusPersistenceService.prepareLoad(player))
                .thenReturn(CompletableFuture.failedFuture(
                        new IllegalStateException("database unavailable")));
        when(progressPersistenceService.prepareLoad(player))
                .thenReturn(CompletableFuture.completedFuture(mock(PreparedPlayerDataLoad.class)));
        when(skillPersistenceService.prepareLoad(player))
                .thenReturn(CompletableFuture.completedFuture(mock(PreparedPlayerDataLoad.class)));
        when(campaignPersistenceService.prepareLoad(player))
                .thenReturn(CompletableFuture.completedFuture(mock(PreparedPlayerDataLoad.class)));

        // Act
        assertThatThrownBy(() -> persistenceService.load(player).join())
                .isInstanceOf(CompletionException.class);

        // Assert
        assertThat(loadCoordinator.getReadiness(player).state())
                .isEqualTo(PlayerDataReadinessState.FAILED);
    }

    @Test
    void staleLoadFailure_ShouldNotFailNewerSession() {
        // Arrange
        UUID player = UUID.randomUUID();
        CompletableFuture<PreparedPlayerDataLoad> staleStatus = new CompletableFuture<>();
        PreparedPlayerDataLoad prepared = mock(PreparedPlayerDataLoad.class);
        when(statusPersistenceService.prepareLoad(player)).thenReturn(
                staleStatus,
                CompletableFuture.completedFuture(prepared));
        when(progressPersistenceService.prepareLoad(player))
                .thenReturn(CompletableFuture.completedFuture(prepared));
        when(skillPersistenceService.prepareLoad(player))
                .thenReturn(CompletableFuture.completedFuture(prepared));
        when(campaignPersistenceService.prepareLoad(player))
                .thenReturn(CompletableFuture.completedFuture(prepared));

        // Act
        CompletableFuture<PlayerDataLoadResult> staleLoad = persistenceService.load(player);
        CompletableFuture<PlayerDataLoadResult> currentLoadFuture = persistenceService.load(player);
        long currentGeneration = loadCoordinator.getReadiness(player).generation();
        staleStatus.completeExceptionally(new IllegalStateException("stale database failure"));
        assertThatThrownBy(staleLoad::join).isInstanceOf(CompletionException.class);
        assertThat(loadCoordinator.getReadiness(player))
                .isEqualTo(new PlayerDataReadiness(currentGeneration, PlayerDataReadinessState.LOADING));
        PlayerDataLoadResult currentLoad = currentLoadFuture.join();
        assertThat(currentLoad.applied()).isTrue();
        var currentSession = new PlayerLoadCoordinator.Session(player, currentLoad.generation());
        assertThat(loadCoordinator.completePostLoad(currentSession, () -> { })).isTrue();

        // Assert
        assertThat(loadCoordinator.getReadiness(player).generation()).isEqualTo(currentLoad.generation());
        assertThat(loadCoordinator.getReadiness(player).state())
                .isEqualTo(PlayerDataReadinessState.READY);
    }

    @Test
    void saveAndRemove_ShouldCompleteAfterQueuedAutosave() {
        UUID player = UUID.randomUUID();
        QueuedExecutor executor = new QueuedExecutor();
        persistenceService = new PlayerDataPersistenceServiceImpl(
                loadCoordinator,
                List.of(skillPersistenceService, progressPersistenceService, statusPersistenceService,
                        campaignPersistenceService, discoveryPersistenceService,
                        achievementPersistenceService, encounterPersistenceService),
                EncounterTestSupport.noActiveEncounters(),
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
                List.of(skillPersistenceService, progressPersistenceService, statusPersistenceService,
                        campaignPersistenceService, discoveryPersistenceService,
                        achievementPersistenceService, encounterPersistenceService),
                EncounterTestSupport.noActiveEncounters(),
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
                List.of(skillPersistenceService, progressPersistenceService, statusPersistenceService,
                        campaignPersistenceService, discoveryPersistenceService,
                        achievementPersistenceService, encounterPersistenceService),
                EncounterTestSupport.noActiveEncounters(),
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

    @Test
    void save_ShouldRetainDirtyAchievementsAfterFailedSaveAndRetry() {
        UUID player = UUID.randomUUID();
        loadCoordinator.beginSession(player);
        playerDataCache.markDirty(player);
        doThrow(new IllegalStateException("DB unavailable")).doNothing()
                .when(achievementPersistenceService).savePlayer(player);

        assertThat(persistenceService.save(player).join()).isFalse();
        assertThat(playerDataCache.isDirty(player)).isTrue();
        verify(achievementPersistenceService, never()).unloadPlayer(player);
        assertThat(persistenceService.save(player).join()).isTrue();
        assertThat(playerDataCache.isDirty(player)).isFalse();
    }

    @Test
    @Timeout(10)
    void continueLoad_ShouldAllowRejoinWhilePreparingPostLoadData() throws Exception {
        UUID player = UUID.randomUUID();
        var session = loadCoordinator.beginSession(player);
        var result = new PlayerDataLoadResult(player, session.generation(), true);
        CountDownLatch preparationStarted = new CountDownLatch(1);
        CountDownLatch finishPreparation = new CountDownLatch(1);
        ExecutorService workers = Executors.newFixedThreadPool(2);
        try {
            var preparing = workers.submit(() -> persistenceService.continueLoad(result, () -> {
                preparationStarted.countDown();
                try {
                    if (!finishPreparation.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("preparation timed out");
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(exception);
                }
            }).join());
            assertThat(preparationStarted.await(5, TimeUnit.SECONDS)).isTrue();

            var rejoin = workers.submit(() -> loadCoordinator.beginSession(player));
            assertThat(rejoin.get(1, TimeUnit.SECONDS).generation()).isGreaterThan(session.generation());
            finishPreparation.countDown();
            preparing.get(5, TimeUnit.SECONDS);
        } finally {
            finishPreparation.countDown();
            workers.shutdownNow();
            workers.awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    @Test
    void applyIfCurrent_ShouldPublishOnlyToTheActiveSession() {
        UUID player = UUID.randomUUID();
        var session = loadCoordinator.beginSession(player);
        var result = new PlayerDataLoadResult(player, session.generation(), true);
        Runnable publication = mock(Runnable.class);

        assertThat(persistenceService.applyIfCurrent(result, publication)).isTrue();
        verify(publication).run();
        clearInvocations(publication);

        loadCoordinator.beginSession(player);

        assertThat(persistenceService.applyIfCurrent(result, publication)).isFalse();
        verifyNoInteractions(publication);
    }

    @Test
    void applyIfCurrent_ShouldRejectAnUnappliedLoad() {
        UUID player = UUID.randomUUID();
        var session = loadCoordinator.beginSession(player);
        var result = new PlayerDataLoadResult(player, session.generation(), false);
        Runnable publication = mock(Runnable.class);

        assertThat(persistenceService.applyIfCurrent(result, publication)).isFalse();
        verifyNoInteractions(publication);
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
