package io.github.kevinkowalczyk.adventara.playerdata.lifecycle;

import static io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState.FAILED;
import static io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState.LOADING;
import static io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState.READY;
import static io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState.UNAVAILABLE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerLoadedEvent;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerDataLifecycleFixture;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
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
        void reconcile_ShouldAddMissingStatusesAndFinishAchievements() {
            loader.reconcile(loaded(pendingLogin())).join();

            verify(lifecycle.questStatuses).initializeMissing(player);
            verify(lifecycle.campaignStatuses).initializeMissing(player);
            verify(lifecycle.achievements).completeLoad(player);
        }

        @Test
        void reconcile_ShouldNotUnlockAnything_BeforeTheJoin() {
            loader.reconcile(loaded(pendingLogin())).join();

            assertThat(lifecycle.scheduler.queuedPlayerTasks()).isZero();
            verifyNoInteractions(lifecycle.questUnlocks, lifecycle.campaignUnlocks);
        }

        @Test
        void reconcile_ShouldSkip_WhenANewerLoginStarted() {
            PlayerDataLoadResult older = loaded(pendingLogin());
            pendingLogin();

            loader.reconcile(older).join();

            verifyNoInteractions(lifecycle.questStatuses, lifecycle.campaignStatuses, lifecycle.achievements);
        }

        @Test
        void reconcile_ShouldFail_WhenStatusesCannotBeStored() {
            doThrow(new IllegalStateException("database unavailable"))
                    .when(lifecycle.questStatuses).initializeMissing(player);

            var reconcile = loader.reconcile(loaded(pendingLogin()));

            assertThat(reconcile).isCompletedExceptionally();
        }
    }

    /** Phase 3, after the join. */
    @Nested
    class CompleteJoin {

        @Test
        void completeJoin_ShouldUnlockInThePlayersContext_ThenBecomeReady() {
            lifecycle.loadedLogin(player);
            long generation = lifecycle.coordinator.getReadiness(player).generation();

            assertThat(loader.completeJoin(player)).isPresent();
            assertThat(lifecycle.readiness(player)).as("before the player task ran").isEqualTo(LOADING);

            lifecycle.scheduler.runPlayerTasks();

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
        void completeJoin_ShouldFindNothing_WithoutAPendingLogin() {
            assertThat(loader.completeJoin(player)).isEmpty();

            assertThat(lifecycle.scheduler.queuedPlayerTasks()).isZero();
        }

        @Test
        void completeJoin_ShouldMarkFailed_WhenThePlayerTaskIsRefused() {
            lifecycle.loadedLogin(player);
            lifecycle.scheduler.rejectPlayerTasks();

            loader.completeJoin(player);

            assertThat(lifecycle.readiness(player)).isEqualTo(FAILED);
            verifyNoInteractions(lifecycle.campaignUnlocks, lifecycle.questUnlocks);
        }

        @Test
        void unlock_ShouldMarkFailed_WhenAnUnlockThrows() {
            lifecycle.loadedLogin(player);
            doThrow(new IllegalStateException("campaign unlock failed"))
                    .when(lifecycle.campaignUnlocks).unlockEligibleCampaigns(player);
            loader.completeJoin(player);

            lifecycle.scheduler.runPlayerTasks();

            assertThat(lifecycle.readiness(player)).isEqualTo(FAILED);
            verify(lifecycle.questUnlocks, never()).unlockEligible(player);
            assertThat(lifecycle.events.eventsOf(PlayerLoadedEvent.class)).isEmpty();
        }

        @Test
        void unlock_ShouldNotRun_WhenThePlayerLeftBeforeTheTask() {
            lifecycle.loadedLogin(player);
            loader.completeJoin(player);
            PlayerLogins.leave(coordinator, player);

            lifecycle.scheduler.runPlayerTasks();

            assertThat(lifecycle.readiness(player)).isEqualTo(UNAVAILABLE);
            verifyNoInteractions(lifecycle.campaignUnlocks, lifecycle.questUnlocks);
        }
    }

    // ------------------------------------------------------------ starting points

    private PlayerLoadCoordinator.Session pendingLogin() {
        return coordinator.beginPendingSession(player).orElseThrow();
    }

    /** Phase 1 done: the login's data is in the caches. */
    private PlayerDataLoadResult loaded(PlayerLoadCoordinator.Session login) {
        return lifecycle.persistence.load(login).join();
    }
}
