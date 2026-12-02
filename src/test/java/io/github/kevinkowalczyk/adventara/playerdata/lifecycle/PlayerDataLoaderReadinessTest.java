package io.github.kevinkowalczyk.adventara.playerdata.lifecycle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.PlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.achievement.application.port.inbound.AchievementLoadCompletion;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignUnlockUseCase;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignStatusInitializer;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerJoinedEvent;
import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadiness;
import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestUnlockUseCase;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusInitializer;
import io.github.kevinkowalczyk.adventara.shared.application.port.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.shared.application.port.DomainEventPublisher;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerLoadedEvent;
import io.github.kevinkowalczyk.adventara.testsupport.TestPlatformTaskScheduler;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.Test;

class PlayerDataLoaderReadinessTest {

    private final DomainEventPublisher eventPublisher = mock(DomainEventPublisher.class);

    @Test
    void load_ShouldRemainLoadingUntilScheduledPlayerUnlockChecksFinish() {
        // Arrange
        UUID player = UUID.randomUUID();
        PlayerLoadCoordinator coordinator = new PlayerLoadCoordinator();
        PlayerLoadCoordinator.Session session = coordinator.beginSession(player);
        PlayerDataLoadResult result = new PlayerDataLoadResult(player, session.generation(), true);
        CompletableFuture<PlayerDataLoadResult> delayedLoad = new CompletableFuture<>();
        QueuedScheduler scheduler = new QueuedScheduler();
        EventBus eventBus = new EventBus();
        Dependencies dependencies = dependencies();
        when(dependencies.persistence().load(player)).thenReturn(delayedLoad);
        when(dependencies.persistence().isCurrent(result)).thenReturn(true, true);
        givenPostLoadWorkCompletesSynchronously(dependencies, result);
        PlayerDataLoader loader = createLoader(coordinator, scheduler, dependencies);
        eventBus.register(loader);
        doAnswer(invocation -> {
            PlayerLoadedEvent loaded = invocation.getArgument(0);
            assertThat(loaded.getPlayer()).isEqualTo(player);
            assertThat(loaded.getGeneration()).isEqualTo(session.generation());
            assertThat(coordinator.getReadiness(player).state())
                    .isEqualTo(PlayerDataReadinessState.READY);
            return null;
        }).when(eventPublisher).publish(any(PlayerLoadedEvent.class));

        // Act
        eventBus.post(new PlayerJoinedEvent(player));
        PlayerDataReadiness beforeLoad = coordinator.getReadiness(player);
        coordinator.applyLoadedData(session, () -> { });
        delayedLoad.complete(result);
        PlayerDataReadiness beforePlayerCallback = coordinator.getReadiness(player);
        scheduler.runNext();
        PlayerDataReadiness afterPlayerCallback = coordinator.getReadiness(player);

        // Assert
        assertThat(beforeLoad.state()).isEqualTo(PlayerDataReadinessState.LOADING);
        assertThat(beforePlayerCallback.state()).isEqualTo(PlayerDataReadinessState.LOADING);
        assertThat(afterPlayerCallback)
                .isEqualTo(new PlayerDataReadiness(session.generation(), PlayerDataReadinessState.READY));
        var order = inOrder(dependencies.campaignLifecycle(), dependencies.questLifecycle(),
                eventPublisher);
        order.verify(dependencies.campaignLifecycle()).unlockEligibleCampaigns(player);
        order.verify(dependencies.questLifecycle()).unlockEligible(player);
        order.verify(eventPublisher).publish(any(PlayerLoadedEvent.class));
        eventBus.unregister(loader);
    }

    @Test
    void rejectedPlayerSchedulerSubmission_ShouldMarkReadinessFailed() {
        // Arrange
        UUID player = UUID.randomUUID();
        PlayerLoadCoordinator coordinator = new PlayerLoadCoordinator();
        PlayerLoadCoordinator.Session session = coordinator.beginSession(player);
        coordinator.applyLoadedData(session, () -> { });
        PlayerDataLoadResult result = new PlayerDataLoadResult(player, session.generation(), true);
        Dependencies dependencies = dependencies();
        givenSuccessfulLoadAndPostLoadWork(dependencies, player, result);
        EventBus eventBus = new EventBus();
        PlayerDataLoader loader = createLoader(
                coordinator, new RejectingScheduler(), dependencies);
        eventBus.register(loader);

        // Act
        eventBus.post(new PlayerJoinedEvent(player));

        // Assert
        assertThat(coordinator.getReadiness(player))
                .isEqualTo(new PlayerDataReadiness(session.generation(), PlayerDataReadinessState.FAILED));
        verify(dependencies.campaignLifecycle(), never()).unlockEligibleCampaigns(player);
        verify(dependencies.questLifecycle(), never()).unlockEligible(player);
        verify(eventPublisher, never()).publish(any());
        eventBus.unregister(loader);
    }

    @Test
    void postLoadPreparationFailure_ShouldMarkReadinessFailed() {
        // Arrange
        UUID player = UUID.randomUUID();
        PlayerLoadCoordinator coordinator = new PlayerLoadCoordinator();
        PlayerLoadCoordinator.Session session = coordinator.beginSession(player);
        coordinator.applyLoadedData(session, () -> { });
        PlayerDataLoadResult result = new PlayerDataLoadResult(player, session.generation(), true);
        Dependencies dependencies = dependencies();
        when(dependencies.persistence().load(player)).thenReturn(
                CompletableFuture.completedFuture(result));
        when(dependencies.persistence().isCurrent(result)).thenReturn(true);
        when(dependencies.persistence().continueLoad(eq(result), any()))
                .thenReturn(CompletableFuture.failedFuture(
                        new IllegalStateException("post-load preparation failed")));
        EventBus eventBus = new EventBus();
        PlayerDataLoader loader = createLoader(coordinator, new QueuedScheduler(), dependencies);
        eventBus.register(loader);

        // Act
        eventBus.post(new PlayerJoinedEvent(player));

        // Assert
        assertThat(coordinator.getReadiness(player))
                .isEqualTo(new PlayerDataReadiness(session.generation(), PlayerDataReadinessState.FAILED));
        verify(eventPublisher, never()).publish(any());
        eventBus.unregister(loader);
    }

    @Test
    void unlockCallbackFailure_ShouldMarkReadinessFailed() {
        // Arrange
        UUID player = UUID.randomUUID();
        PlayerLoadCoordinator coordinator = new PlayerLoadCoordinator();
        PlayerLoadCoordinator.Session session = coordinator.beginSession(player);
        coordinator.applyLoadedData(session, () -> { });
        PlayerDataLoadResult result = new PlayerDataLoadResult(player, session.generation(), true);
        Dependencies dependencies = dependencies();
        givenSuccessfulLoadAndPostLoadWork(dependencies, player, result);
        doThrow(new IllegalStateException("campaign unlock failed"))
                .when(dependencies.campaignLifecycle()).unlockEligibleCampaigns(player);
        QueuedScheduler scheduler = new QueuedScheduler();
        EventBus eventBus = new EventBus();
        PlayerDataLoader loader = createLoader(coordinator, scheduler, dependencies);
        eventBus.register(loader);

        // Act
        eventBus.post(new PlayerJoinedEvent(player));
        scheduler.runNext();

        // Assert
        assertThat(coordinator.getReadiness(player))
                .isEqualTo(new PlayerDataReadiness(session.generation(), PlayerDataReadinessState.FAILED));
        verify(dependencies.questLifecycle(), never()).unlockEligible(player);
        verify(eventPublisher, never()).publish(any());
        eventBus.unregister(loader);
    }

    @Test
    void acceptedButUnrunPlayerCallback_ShouldRemainLoadingAndLogoutShouldBeUnavailable() {
        // Arrange
        UUID player = UUID.randomUUID();
        PlayerLoadCoordinator coordinator = new PlayerLoadCoordinator();
        PlayerLoadCoordinator.Session session = coordinator.beginSession(player);
        coordinator.applyLoadedData(session, () -> { });
        PlayerDataLoadResult result = new PlayerDataLoadResult(player, session.generation(), true);
        Dependencies dependencies = dependencies();
        givenSuccessfulLoadAndPostLoadWork(dependencies, player, result);
        QueuedScheduler scheduler = new QueuedScheduler();
        EventBus eventBus = new EventBus();
        PlayerDataLoader loader = createLoader(coordinator, scheduler, dependencies);
        eventBus.register(loader);

        // Act
        eventBus.post(new PlayerJoinedEvent(player));
        PlayerDataReadiness scheduled = coordinator.getReadiness(player);
        coordinator.endCurrentSession(player);
        scheduler.runNext();

        // Assert
        assertThat(scheduled.state()).isEqualTo(PlayerDataReadinessState.LOADING);
        assertThat(coordinator.getReadiness(player).state())
                .isEqualTo(PlayerDataReadinessState.UNAVAILABLE);
        verify(dependencies.campaignLifecycle(), never()).unlockEligibleCampaigns(player);
        verify(dependencies.questLifecycle(), never()).unlockEligible(player);
        verify(eventPublisher, never()).publish(any());
        eventBus.unregister(loader);
    }

    @Test
    void stalePlayerCallback_ShouldNotUnlockDataAfterPlayerRejoins() {
        // Arrange
        UUID player = UUID.randomUUID();
        PlayerLoadCoordinator coordinator = new PlayerLoadCoordinator();
        PlayerLoadCoordinator.Session oldSession = coordinator.beginSession(player);
        coordinator.applyLoadedData(oldSession, () -> { });
        PlayerDataLoadResult oldResult = new PlayerDataLoadResult(
                player, oldSession.generation(), true);
        Dependencies dependencies = dependencies();
        givenSuccessfulLoadAndPostLoadWork(dependencies, player, oldResult);
        QueuedScheduler scheduler = new QueuedScheduler();
        EventBus eventBus = new EventBus();
        PlayerDataLoader loader = createLoader(coordinator, scheduler, dependencies);
        eventBus.register(loader);

        // Act
        eventBus.post(new PlayerJoinedEvent(player));
        PlayerLoadCoordinator.Session newSession = coordinator.beginSession(player);
        scheduler.runNext();

        // Assert
        assertThat(coordinator.getReadiness(player))
                .isEqualTo(new PlayerDataReadiness(
                        newSession.generation(), PlayerDataReadinessState.LOADING));
        verify(dependencies.campaignLifecycle(), never()).unlockEligibleCampaigns(player);
        verify(dependencies.questLifecycle(), never()).unlockEligible(player);
        verify(eventPublisher, never()).publish(any());
        eventBus.unregister(loader);
    }

    private static Dependencies dependencies() {
        return new Dependencies(
                mock(QuestStatusInitializer.class),
                mock(QuestUnlockUseCase.class),
                mock(CampaignStatusInitializer.class),
                mock(CampaignUnlockUseCase.class),
                mock(PlayerDataPersistenceService.class),
                mock(AchievementLoadCompletion.class));
    }

    private static void givenSuccessfulLoadAndPostLoadWork(
            Dependencies dependencies,
            UUID player,
            PlayerDataLoadResult result
    ) {
        when(dependencies.persistence().load(player))
                .thenReturn(CompletableFuture.completedFuture(result));
        when(dependencies.persistence().isCurrent(result)).thenReturn(true, true);
        givenPostLoadWorkCompletesSynchronously(dependencies, result);
    }

    private static void givenPostLoadWorkCompletesSynchronously(
            Dependencies dependencies,
            PlayerDataLoadResult result
    ) {
        UUID player = result.player();
        when(dependencies.persistence().continueLoad(eq(result), any())).thenAnswer(invocation -> {
            invocation.<Runnable>getArgument(1).run();
            return CompletableFuture.completedFuture(null);
        });
        when(dependencies.persistence().applyIfCurrent(eq(result), any())).thenAnswer(invocation -> {
            invocation.<Runnable>getArgument(1).run();
            return true;
        });
    }

    private PlayerDataLoader createLoader(
            PlayerLoadCoordinator coordinator,
            PlatformTaskScheduler scheduler,
            Dependencies dependencies
    ) {
        return new PlayerDataLoader(
                mock(DomainEventSubscriptions.class),
                eventPublisher,
                dependencies.statusInitializer(),
                scheduler,
                dependencies.questLifecycle(),
                dependencies.campaignStatusInitializer(),
                dependencies.campaignLifecycle(),
                dependencies.persistence(),
                coordinator,
                dependencies.achievementService());
    }

    private record Dependencies(
            QuestStatusInitializer statusInitializer,
            QuestUnlockUseCase questLifecycle,
            CampaignStatusInitializer campaignStatusInitializer,
            CampaignUnlockUseCase campaignLifecycle,
            PlayerDataPersistenceService persistence,
            AchievementLoadCompletion achievementService
    ) {
    }

    private static final class QueuedScheduler extends TestPlatformTaskScheduler {
        private final Queue<Runnable> tasks = new ArrayDeque<>();

        @Override
        public boolean executeForPlayer(UUID playerId, Runnable task) {
            tasks.add(task);
            return true;
        }

        private void runNext() {
            tasks.remove().run();
        }
    }

    private static final class RejectingScheduler extends TestPlatformTaskScheduler {
        @Override
        public boolean executeForPlayer(UUID playerId, Runnable task) {
            return false;
        }
    }
}
