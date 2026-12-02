package io.github.kevinkowalczyk.adventara.playerdata.lifecycle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.mock;

import io.github.kevinkowalczyk.adventara.testsupport.TestPlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.achievement.application.port.inbound.AchievementLoadCompletion;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignUnlockUseCase;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignStatusInitializer;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerJoinedEvent;
import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadiness;
import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestUnlockUseCase;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusInitializer;
import io.github.kevinkowalczyk.adventara.shared.application.port.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.shared.application.port.DomainEventPublisher;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.Test;

class PlayerDataLoaderTest {

    private final PlayerLoadCoordinator loadCoordinator = new PlayerLoadCoordinator();

    @Test
    void currentLoad_ShouldInitializeMissingCampaigns() {
        UUID player = UUID.randomUUID();
        PlayerLoadCoordinator.Session session = loadCoordinator.beginSession(player);
        loadCoordinator.applyLoadedData(session, () -> { });
        EventBus eventBus = new EventBus();
        QuestStatusInitializer statusInitializer = mock(QuestStatusInitializer.class);
        QuestUnlockUseCase lifecycleService = mock(QuestUnlockUseCase.class);
        CampaignStatusInitializer campaignStatusInitializer = mock(CampaignStatusInitializer.class);
        CampaignUnlockUseCase campaignLifecycleService = mock(CampaignUnlockUseCase.class);
        PlayerDataPersistenceService persistenceService = mock(PlayerDataPersistenceService.class);
        AchievementLoadCompletion achievementService = mock(AchievementLoadCompletion.class);
        PlayerDataLoadResult result = new PlayerDataLoadResult(player, session.generation(), true);
        when(persistenceService.load(player)).thenReturn(CompletableFuture.completedFuture(result));
        when(persistenceService.isCurrent(result)).thenReturn(true);
        when(persistenceService.continueLoad(eq(result), any())).thenAnswer(invocation -> {
            invocation.<Runnable>getArgument(1).run();
            return CompletableFuture.completedFuture(null);
        });
        when(persistenceService.applyIfCurrent(eq(result), any())).thenAnswer(invocation -> {
            invocation.<Runnable>getArgument(1).run();
            return true;
        });

        PlayerDataLoader loader = new PlayerDataLoader(mock(DomainEventSubscriptions.class),
                mock(DomainEventPublisher.class),
                statusInitializer,
                new TestPlatformTaskScheduler(),
                lifecycleService,
                campaignStatusInitializer,
                campaignLifecycleService,
                persistenceService,
                loadCoordinator,
                achievementService
        );
        eventBus.register(loader);

        eventBus.post(new PlayerJoinedEvent(player));

        verify(achievementService).completeLoad(player);
        verify(persistenceService).applyIfCurrent(eq(result), any());
        verify(campaignStatusInitializer).initializeMissing(player);
        verify(campaignLifecycleService).unlockEligibleCampaigns(player);
        verify(lifecycleService).unlockEligible(player);
        assertThat(loadCoordinator.getReadiness(player))
                .isEqualTo(new PlayerDataReadiness(session.generation(), PlayerDataReadinessState.READY));
        eventBus.unregister(loader);
    }

    @Test
    void staleLoad_ShouldNotRunPostLoadActions() {
        UUID player = UUID.randomUUID();
        EventBus eventBus = new EventBus();
        QuestStatusInitializer statusInitializer = mock(QuestStatusInitializer.class);
        QuestUnlockUseCase lifecycleService = mock(QuestUnlockUseCase.class);
        CampaignStatusInitializer campaignStatusInitializer = mock(CampaignStatusInitializer.class);
        CampaignUnlockUseCase campaignLifecycleService = mock(CampaignUnlockUseCase.class);
        PlayerDataPersistenceService persistenceService = mock(PlayerDataPersistenceService.class);
        AchievementLoadCompletion achievementService = mock(AchievementLoadCompletion.class);
        PlayerDataLoadResult staleResult = new PlayerDataLoadResult(player, 1, false);
        when(persistenceService.load(player)).thenReturn(CompletableFuture.completedFuture(staleResult));

        PlayerDataLoader loader = new PlayerDataLoader(mock(DomainEventSubscriptions.class),
                mock(DomainEventPublisher.class),
                statusInitializer,
                new TestPlatformTaskScheduler(),
                lifecycleService,
                campaignStatusInitializer,
                campaignLifecycleService,
                persistenceService,
                loadCoordinator,
                achievementService
        );
        eventBus.register(loader);

        eventBus.post(new PlayerJoinedEvent(player));

        verify(persistenceService, never()).continueLoad(any(), any());
        verifyNoInteractions(
                achievementService,
                statusInitializer,
                lifecycleService,
                campaignStatusInitializer,
                campaignLifecycleService
        );
        eventBus.unregister(loader);
    }

    @Test
    void rejoinBeforeMainThreadCallback_ShouldSuppressUnlock() {
        UUID player = UUID.randomUUID();
        PlayerLoadCoordinator.Session oldSession = loadCoordinator.beginSession(player);
        loadCoordinator.applyLoadedData(oldSession, () -> { });
        EventBus eventBus = new EventBus();
        QueuedPlatformTaskScheduler taskScheduler = new QueuedPlatformTaskScheduler();
        QuestStatusInitializer statusInitializer = mock(QuestStatusInitializer.class);
        QuestUnlockUseCase lifecycleService = mock(QuestUnlockUseCase.class);
        CampaignStatusInitializer campaignStatusInitializer = mock(CampaignStatusInitializer.class);
        CampaignUnlockUseCase campaignLifecycleService = mock(CampaignUnlockUseCase.class);
        PlayerDataPersistenceService persistenceService = mock(PlayerDataPersistenceService.class);
        AchievementLoadCompletion achievementService = mock(AchievementLoadCompletion.class);
        PlayerDataLoadResult result = new PlayerDataLoadResult(player, oldSession.generation(), true);
        when(persistenceService.load(player)).thenReturn(CompletableFuture.completedFuture(result));
        when(persistenceService.isCurrent(result)).thenReturn(true, true);
        when(persistenceService.applyIfCurrent(eq(result), any())).thenAnswer(invocation -> {
            invocation.<Runnable>getArgument(1).run();
            return true;
        });
        when(persistenceService.continueLoad(eq(result), any())).thenAnswer(invocation -> {
            invocation.<Runnable>getArgument(1).run();
            return CompletableFuture.completedFuture(null);
        });

        PlayerDataLoader loader = new PlayerDataLoader(mock(DomainEventSubscriptions.class),
                mock(DomainEventPublisher.class),
                statusInitializer,
                taskScheduler,
                lifecycleService,
                campaignStatusInitializer,
                campaignLifecycleService,
                persistenceService,
                loadCoordinator,
                achievementService
        );
        eventBus.register(loader);

        eventBus.post(new PlayerJoinedEvent(player));
        assertThat(taskScheduler.scheduledPlayer).as("unlock callbacks must use the player's context")
                .isEqualTo(player);
        PlayerLoadCoordinator.Session newSession = loadCoordinator.beginSession(player);
        taskScheduler.runNext();

        verify(lifecycleService, never()).unlockEligible(player);
        verify(campaignLifecycleService, never()).unlockEligibleCampaigns(player);
        assertThat(loadCoordinator.getReadiness(player))
                .isEqualTo(new PlayerDataReadiness(newSession.generation(), PlayerDataReadinessState.LOADING));
        eventBus.unregister(loader);
    }

    private static final class QueuedPlatformTaskScheduler extends TestPlatformTaskScheduler {
        private final Queue<Runnable> tasks = new ArrayDeque<>();
        private UUID scheduledPlayer;

        @Override
        public void executeGlobal(Runnable task) {
            throw new AssertionError("Player callbacks must not use the global context");
        }

        @Override
        public boolean executeForPlayer(UUID playerId, Runnable task) {
            scheduledPlayer = playerId;
            tasks.add(task);
            return true;
        }

        @Override
        public boolean executeAt(UUID worldId, int x, int z, Runnable task) {
            throw new AssertionError("Player callbacks must follow the player, not a fixed position");
        }

        void runNext() {
            tasks.remove().run();
        }
    }
}
