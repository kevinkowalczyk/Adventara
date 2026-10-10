package de.htwsaar.stl.adventara.encounters.infrastructure.listener;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

import de.htwsaar.stl.adventara.encounters.domain.events.EncounterFinishedEvent;
import de.htwsaar.stl.adventara.encounters.domain.model.EncounterStatus;
import de.htwsaar.stl.adventara.encounters.domain.model.session.EncounterOutcome;
import de.htwsaar.stl.adventara.encounters.domain.service.EncounterLifecycleService;
import de.htwsaar.stl.adventara.encounters.infrastructure.cache.EncounterCacheImpl;
import de.htwsaar.stl.adventara.encounters.infrastructure.lifecycle.EncounterLifecycleServiceImpl;
import de.htwsaar.stl.adventara.encounters.infrastructure.status.service.EncounterStatusServiceImpl;
import de.htwsaar.stl.adventara.playerdata.cache.PlayerDataCacheImpl;
import de.htwsaar.stl.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import de.htwsaar.stl.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import de.htwsaar.stl.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

public class EncounterOutcomeListenerTest {
    private final UUID player = UUID.randomUUID();
    private final PlayerLoadCoordinator coordinator = new PlayerLoadCoordinator();
    private final PlayerDataCacheImpl dirty = new PlayerDataCacheImpl();
    private final EncounterCacheImpl cache = new EncounterCacheImpl(dirty);
    private final EventBus events = new EventBus();
    private final EventBus failingEvents = new EventBus();
    private final EncounterLifecycleService lifecycle = new EncounterLifecycleServiceImpl(
            new EncounterStatusServiceImpl(cache, new GreenrobotDomainEventPublisher(events)));
    private final EncounterOutcomeListener listener =
            new EncounterOutcomeListener(mock(DomainEventSubscriptions.class),
                    new GreenrobotDomainEventPublisher(events), lifecycle, coordinator);
    private final EncounterLifecycleService failingLifecycle =
            mock(EncounterLifecycleService.class);
    private final EncounterOutcomeListener failingListener =
            new EncounterOutcomeListener(mock(DomainEventSubscriptions.class), new GreenrobotDomainEventPublisher(failingEvents),
                    failingLifecycle, coordinator);
    private PlayerLoadCoordinator.Session login;
    private CompletableFuture<Void> nestedApplication;
    private boolean deferredInsideHandler;

    @Test
    void springLifecycle_ShouldRegisterAfterInitializationAndUnregisterBeforeDestruction() {
        EventBus eventBus = new EventBus();
        DomainEventSubscriptions subscriptions =
                new GreenrobotDomainEventSubscriptions(eventBus);
        EncounterOutcomeListener springListener;
        try (var context = new AnnotationConfigApplicationContext()) {
            context.registerBean(DomainEventSubscriptions.class, () -> subscriptions);
            context.registerBean(DomainEventPublisher.class,
                    () -> new GreenrobotDomainEventPublisher(eventBus));
            context.registerBean(EncounterLifecycleService.class,
                    () -> mock(EncounterLifecycleService.class));
            context.registerBean(PlayerLoadCoordinator.class, PlayerLoadCoordinator::new);
            context.register(EncounterOutcomeListener.class);
            context.refresh();
            springListener = context.getBean(EncounterOutcomeListener.class);

            assertThat(eventBus.isRegistered(springListener)).isTrue();
        }
        assertThat(eventBus.isRegistered(springListener)).isFalse();
    }

    @BeforeEach
    void setUp() {
        events.register(listener);
        login = coordinator.beginSession(player);
        coordinator.applyLoadedData(login,
                () -> cache.putAll(player, Map.of("rescue", EncounterStatus.INCOMPLETE)));
    }

    @AfterEach
    void tearDown() {
        events.unregister(listener);
        failingEvents.unregister(failingListener);
    }

    @Test
    void nestedEvent_ShouldAcknowledgeOnlyAfterTheQueuedResultWasApplied() {
        // Arrange
        events.register(this);
        // Act
        events.post("finish");
        // Assert
        assertThat(deferredInsideHandler).isTrue();
        assertThat(nestedApplication).isCompleted();
        assertThat(cache.get(player, "rescue")).contains(EncounterStatus.COMPLETED);
    }

    @Test
    void rejoinBeforeCacheHandover_ShouldStillApplyTheOldResultForItsPendingSave() {
        // Arrange
        coordinator.endCurrentSession(player);
        var newer = coordinator.beginSession(player);
        // Act
        var applied = listener.publish(result(EncounterOutcome.COMPLETED)).toCompletableFuture();
        // Assert
        assertThat(applied).isCompleted();
        assertThat(coordinator.currentSession(player)).isEmpty();
        assertThat(cache.get(player, "rescue")).contains(EncounterStatus.COMPLETED);
        coordinator.applyLoadedData(newer, () -> { });
        assertThat(coordinator.currentSession(player)).contains(newer);
    }

    @Test
    void resultFromOldCacheGeneration_ShouldNotChangeTheNewlyLoadedLogin() {
        // Arrange
        var newer = coordinator.beginSession(player);
        coordinator.applyLoadedData(newer, () -> { });
        // Act
        var applied = listener.publish(result(EncounterOutcome.COMPLETED)).toCompletableFuture();
        // Assert
        assertThat(applied).isCompleted();
        assertThat(cache.get(player, "rescue")).contains(EncounterStatus.INCOMPLETE);
        assertThat(dirty.isDirty(player)).isFalse();
    }

    @Test
    void unloadedPlayer_ShouldAcknowledgeWithoutRecreatingCacheData() {
        // Arrange
        coordinator.endCurrentSession(player);
        coordinator.applyIfInactive(login, () -> cache.remove(player));
        // Act
        var applied = listener.publish(result(EncounterOutcome.FAILED)).toCompletableFuture();
        // Assert
        assertThat(applied).isCompleted();
        assertThat(cache.getAllCached()).isEmpty();
        assertThat(dirty.isDirty(player)).isFalse();
    }

    @Test
    void lifecycleFailure_ShouldFailTheAcknowledgementInsteadOfHanging() {
        // Arrange
        doThrow(new IllegalStateException("update failed"))
                .when(failingLifecycle).completeEncounter(any(), any());
        failingEvents.register(failingListener);
        // Act
        var applied = failingListener.publish(result(EncounterOutcome.COMPLETED))
                .toCompletableFuture();
        // Assert
        assertThat(applied).isCompletedExceptionally();
        assertThat(cache.get(player, "rescue")).contains(EncounterStatus.INCOMPLETE);
    }

    @Subscribe
    public void onNested(String ignored) {
        nestedApplication = listener.publish(result(EncounterOutcome.COMPLETED))
                .toCompletableFuture();
        deferredInsideHandler = !nestedApplication.isDone();
    }

    private EncounterFinishedEvent result(EncounterOutcome outcome) {
        return new EncounterFinishedEvent(
                UUID.randomUUID(), player, "rescue", login.generation(), outcome);
    }
}
