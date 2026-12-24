package io.github.kevinkowalczyk.adventara.playerdata.lifecycle;

import static io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState.FAILED;
import static io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState.LOADING;
import static io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState.READY;
import static io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState.UNAVAILABLE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import io.github.kevinkowalczyk.adventara.playerdata.application.port.outbound.PlayerLoadParticipant;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerLoadedEvent;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerDataLifecycleFixture;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class PlayerDataLoaderTest {

    private final UUID player = UUID.randomUUID();
    private final PlayerDataLifecycleFixture lifecycle = PlayerDataLifecycleFixture.create();
    private final PlayerLoadCoordinator coordinator = lifecycle.coordinator;
    private final PlayerDataLoader loader = lifecycle.loader;

    /** Phase 2, during pre-login. */
    @Nested
    class Reconcile {

        @Test
        void addsMissingStatusesAndFinishesAchievements() {
            // Act
            loader.reconcile(pendingLogin());

            // Assert
            verify(lifecycle.questStatuses).initializeMissing(player);
            verify(lifecycle.campaignStatuses).initializeMissing(player);
            verify(lifecycle.achievements).completeLoad(player);
        }

        @Test
        void completesTheLoadOnlyAfterEveryParticipantReconciled() {
            // Arrange
            PlayerLoadParticipant first = mock(PlayerLoadParticipant.class);
            PlayerLoadParticipant second = mock(PlayerLoadParticipant.class);
            PlayerDataLoader twoParticipants = new PlayerDataLoader(
                    lifecycle.events, lifecycle.scheduler, coordinator, List.of(first, second));

            // Act
            twoParticipants.reconcile(pendingLogin());

            // Assert
            var order = inOrder(first, second);
            order.verify(first).reconcile(player);
            order.verify(second).reconcile(player);
            order.verify(first).completeLoad(player);
            order.verify(second).completeLoad(player);
        }

        @Test
        void unlocksNothingBeforeTheJoin() {
            // Act
            loader.reconcile(pendingLogin());

            // Assert
            assertThat(lifecycle.scheduler.queuedPlayerTasks()).isZero();
            verifyNoInteractions(lifecycle.questUnlocks, lifecycle.campaignUnlocks);
        }

        @Test
        void doesNotCompleteAchievementsWhenANewerLoginStarted() {
            // Arrange
            var older = pendingLogin();
            pendingLogin();

            // Act
            loader.reconcile(older);

            // Assert
            verifyNoInteractions(lifecycle.achievements);
        }

        @Test
        void throwsWhenStatusesCannotBeStored() {
            // Arrange
            doThrow(new IllegalStateException("database unavailable"))
                    .when(lifecycle.questStatuses).initializeMissing(player);

            // Act & Assert
            assertThatThrownBy(() -> loader.reconcile(pendingLogin()))
                    .isInstanceOf(IllegalStateException.class);
        }
    }

    /** Phase 3, after the join. */
    @Nested
    class CompleteJoin {

        @Test
        void unlocksInThePlayersContextThenBecomesReady() {
            // Arrange
            lifecycle.loadedLogin(player);
            long generation = lifecycle.coordinator.getReadiness(player).generation();

            // Act
            var joined = loader.completeJoin(player);

            // Assert
            assertThat(joined).isPresent();
            assertThat(lifecycle.readiness(player)).as("before the player task ran").isEqualTo(LOADING);

            // Act
            lifecycle.scheduler.runPlayerTasks();

            // Assert
            assertThat(lifecycle.readiness(player)).isEqualTo(READY);
            var order = inOrder(lifecycle.campaignUnlocks, lifecycle.questUnlocks);
            order.verify(lifecycle.campaignUnlocks).unlockEligibleCampaigns(player);
            order.verify(lifecycle.questUnlocks).unlockEligible(player);
            assertThat(lifecycle.events.eventsOf(PlayerLoadedEvent.class))
                    .singleElement()
                    .extracting(PlayerLoadedEvent::getGeneration)
                    .isEqualTo(generation);
        }

        @Test
        void findsNothingWithoutAPendingLogin() {
            // Act
            var joined = loader.completeJoin(player);

            // Assert
            assertThat(joined).isEmpty();
            assertThat(lifecycle.scheduler.queuedPlayerTasks()).isZero();
        }

        @Test
        void marksFailedWhenThePlayerTaskIsRefused() {
            // Arrange
            lifecycle.loadedLogin(player);
            lifecycle.scheduler.rejectPlayerTasks();

            // Act
            loader.completeJoin(player);

            // Assert
            assertThat(lifecycle.readiness(player)).isEqualTo(FAILED);
            verifyNoInteractions(lifecycle.campaignUnlocks, lifecycle.questUnlocks);
        }

        @Test
        void marksFailedWhenAnUnlockThrows() {
            // Arrange
            lifecycle.loadedLogin(player);
            doThrow(new IllegalStateException("campaign unlock failed"))
                    .when(lifecycle.campaignUnlocks).unlockEligibleCampaigns(player);

            // Act
            loader.completeJoin(player);
            lifecycle.scheduler.runPlayerTasks();

            // Assert
            assertThat(lifecycle.readiness(player)).isEqualTo(FAILED);
            verify(lifecycle.questUnlocks, never()).unlockEligible(player);
            assertThat(lifecycle.events.eventsOf(PlayerLoadedEvent.class)).isEmpty();
        }

        @Test
        void doesNotRunWhenThePlayerLeftBeforeTheTask() {
            // Arrange
            lifecycle.loadedLogin(player);

            // Act
            loader.completeJoin(player);
            PlayerLogins.leave(coordinator, player);
            lifecycle.scheduler.runPlayerTasks();

            // Assert
            assertThat(lifecycle.readiness(player)).isEqualTo(UNAVAILABLE);
            verifyNoInteractions(lifecycle.campaignUnlocks, lifecycle.questUnlocks);
        }
    }

    // ------------------------------------------------------------ starting points

    private PlayerLoadCoordinator.Session pendingLogin() {
        return coordinator.beginPendingSession(player).orElseThrow();
    }
}
