package io.github.kevinkowalczyk.adventara.encounters.infrastructure.listener;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.PlayerEncounterStatuses;
import io.github.kevinkowalczyk.adventara.encounters.application.service.EncounterOutcomeService;
import io.github.kevinkowalczyk.adventara.encounters.application.service.EncounterStatusQueryService;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterFinishedEvent;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterOutcome;
import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterOutcomeRecorder;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.EncounterCache;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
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
    private final PlayerDataCache dirty = new PlayerDataCache();
    private final EncounterCache cache = new EncounterCache(dirty);
    private final EventBus events = new EventBus();
    private final EventBus failingEvents = new EventBus();
    private final EncounterOutcomeRecorder lifecycle = new EncounterOutcomeService(cache, new GreenrobotDomainEventPublisher(events));
    private final EncounterOutcomeListener listener =
            new EncounterOutcomeListener(mock(DomainEventSubscriptions.class),
                    new GreenrobotDomainEventPublisher(events), lifecycle, coordinator);
    private final EncounterOutcomeRecorder failingLifecycle =
            mock(EncounterOutcomeRecorder.class);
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
            context.registerBean(EncounterOutcomeRecorder.class,
                    () -> mock(EncounterOutcomeRecorder.class));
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
        login = PlayerLogins.join(coordinator, player);
        coordinator.applyLoadedData(login,
                () -> cache.putAll(new PlayerEncounterStatuses(player, Map.of(EncounterId.of("rescue"), EncounterStatus.INCOMPLETE))));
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
        assertThat(cache.get(player, EncounterId.of("rescue"))).contains(EncounterStatus.COMPLETED);
    }

    @Test
    void rejoinBeforeCacheHandover_ShouldStillApplyTheOldResultForItsPendingSave() {
        // Arrange
        PlayerLogins.leave(coordinator, player);
        var newer = PlayerLogins.join(coordinator, player);
        // Act
        var applied = listener.publish(result(EncounterOutcome.COMPLETED)).toCompletableFuture();
        // Assert
        assertThat(applied).isCompleted();
        assertThat(coordinator.currentSession(player)).isEmpty();
        assertThat(cache.get(player, EncounterId.of("rescue"))).contains(EncounterStatus.COMPLETED);
        coordinator.applyLoadedData(newer, () -> { });
        assertThat(coordinator.currentSession(player)).contains(newer);
    }

    @Test
    void resultFromOldCacheGeneration_ShouldNotChangeTheNewlyLoadedLogin() {
        // Arrange
        var newer = PlayerLogins.join(coordinator, player);
        coordinator.applyLoadedData(newer, () -> { });
        // Act
        var applied = listener.publish(result(EncounterOutcome.COMPLETED)).toCompletableFuture();
        // Assert
        assertThat(applied).isCompleted();
        assertThat(cache.get(player, EncounterId.of("rescue"))).contains(EncounterStatus.INCOMPLETE);
        assertThat(dirty.isDirty(player)).isFalse();
    }

    @Test
    void unloadedPlayer_ShouldAcknowledgeWithoutRecreatingCacheData() {
        // Arrange
        PlayerLogins.leave(coordinator, player);
        coordinator.applyIfInactive(login, () -> true, () -> cache.remove(player));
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
        assertThat(cache.get(player, EncounterId.of("rescue"))).contains(EncounterStatus.INCOMPLETE);
    }

    @Subscribe
    public void onNested(String ignored) {
        nestedApplication = listener.publish(result(EncounterOutcome.COMPLETED))
                .toCompletableFuture();
        deferredInsideHandler = !nestedApplication.isDone();
    }

    private EncounterFinishedEvent result(EncounterOutcome outcome) {
        return new EncounterFinishedEvent(
                UUID.randomUUID(), player, EncounterId.of("rescue"), login.generation(), outcome);
    }
}
