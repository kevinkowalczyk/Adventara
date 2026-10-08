package de.htwsaar.stl.adventara.encounters.infrastructure.listener;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.adventara.encounters.domain.events.EncounterFinishedEvent;
import de.htwsaar.stl.adventara.encounters.domain.model.EncounterStatus;
import de.htwsaar.stl.adventara.encounters.domain.model.session.EncounterOutcome;
import de.htwsaar.stl.adventara.encounters.domain.service.EncounterLifecycleService;
import de.htwsaar.stl.adventara.encounters.infrastructure.cache.EncounterCacheImpl;
import de.htwsaar.stl.adventara.encounters.infrastructure.lifecycle.EncounterLifecycleServiceImpl;
import de.htwsaar.stl.adventara.encounters.infrastructure.status.service.EncounterStatusServiceImpl;
import de.htwsaar.stl.adventara.playerdata.cache.PlayerDataCacheImpl;
import de.htwsaar.stl.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class EncounterOutcomeListenerTest {
    private final UUID player = UUID.randomUUID();
    private final PlayerLoadCoordinator coordinator = new PlayerLoadCoordinator();
    private final PlayerDataCacheImpl dirty = new PlayerDataCacheImpl();
    private final EncounterCacheImpl cache = new EncounterCacheImpl(dirty);
    private final EventBus events = new EventBus();
    private final EncounterLifecycleService lifecycle = new EncounterLifecycleServiceImpl(
            new EncounterStatusServiceImpl(cache, events));
    private final EncounterOutcomeListener listener =
            new EncounterOutcomeListener(events, lifecycle, coordinator);
    private final EncounterLifecycleService failingLifecycle =
            mock(EncounterLifecycleService.class);
    private final EncounterOutcomeListener failingListener =
            new EncounterOutcomeListener(new EventBus(), failingLifecycle, coordinator);
    private PlayerLoadCoordinator.Session login;
    private CompletableFuture<Void> nestedApplication;
    private boolean deferredInsideHandler;

    @BeforeEach
    void setUp() {
        listener.register();
        login = coordinator.beginSession(player);
        coordinator.applyLoadedData(login,
                () -> cache.putAll(player, Map.of("rescue", EncounterStatus.INCOMPLETE)));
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
        failingListener.register();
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
