package io.github.kevinkowalczyk.adventara.playerdata.application.service;

import static io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState.LOADING;
import static io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState.READY;
import static io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState.UNAVAILABLE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.playerdata.application.model.PreparedLogin;
import io.github.kevinkowalczyk.adventara.playerdata.domain.exception.AlreadyOnlineException;
import io.github.kevinkowalczyk.adventara.playerdata.domain.exception.LoginSupersededException;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataLoader;
import io.github.kevinkowalczyk.adventara.testsupport.FakePlayerDataPart;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerDataLifecycleFixture;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletionException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class PlayerLoginServiceTest {

    private final UUID player = UUID.randomUUID();
    private final PlayerDataLifecycleFixture lifecycle = PlayerDataLifecycleFixture.create();
    private final PlayerLoginService logins = lifecycle.logins;
    private final FakePlayerDataPart quests = lifecycle.quests;

    @Nested
    class PreLogin {

        @Test
        void prepareLogin_ShouldLoadAndReconcile_WithoutPuttingThePlayerOnline() {
            logins.prepareLogin(logins.begin(player)).join();

            assertThat(quests.isLoaded()).isTrue();
            assertThat(lifecycle.readiness(player)).isEqualTo(LOADING);
            assertThat(lifecycle.coordinator.isOnline(player)).isFalse();
        }

        @Test
        void begin_ShouldRefuse_WhilePlayerIsOnline() {
            lifecycle.onlinePlayer(player);

            assertThatThrownBy(() -> logins.begin(player)).isInstanceOf(AlreadyOnlineException.class);
        }

        @Test
        void prepareLogin_ShouldFailAndCleanUp_WhenTheLoadFails() {
            quests.failNextLoad();

            assertThatThrownBy(() -> logins.prepareLogin(logins.begin(player)).join())
                    .isInstanceOf(CompletionException.class);

            assertThat(lifecycle.readiness(player)).isEqualTo(UNAVAILABLE);
            assertThat(quests.isUnloaded()).isTrue();
            assertThat(logins.begin(player)).as("the player can try again").isNotNull();
        }

        @Test
        void prepareLogin_ShouldFail_WhenANewerConnectionWon() {
            FakePlayerDataPart.HeldLoad olderQuests = quests.holdNextLoad();
            var older = logins.prepareLogin(logins.begin(player));
            var newer = logins.prepareLogin(logins.begin(player));

            olderQuests.complete();

            assertThatThrownBy(older::join).hasCauseInstanceOf(LoginSupersededException.class);
            newer.join();
            assertThat(quests.appliedLoads()).containsExactly(2);
        }

        @Test
        void abandonPending_ShouldStopALoadThatIsStillRunning() {
            FakePlayerDataPart.HeldLoad heldQuests = quests.holdNextLoad();
            PreparedLogin login = logins.begin(player);
            var load = logins.prepareLogin(login);

            logins.abandonPending(login);   // e.g. the pre-login listener timed out
            heldQuests.complete();

            assertThatThrownBy(load::join).hasCauseInstanceOf(LoginSupersededException.class);
            assertThat(quests.isLoaded()).isFalse();
            assertThat(quests.isUnloaded()).isTrue();
        }

        @Test
        void abandonPending_ShouldUnloadALoadedLogin() {
            PreparedLogin login = lifecycle.loadedLogin(player);

            logins.abandonPending(login);

            assertThat(quests.isUnloaded()).isTrue();
            assertThat(lifecycle.readiness(player)).isEqualTo(UNAVAILABLE);
            assertThat(logins.join(player)).isFalse();
        }

        @Test
        void abandonPending_ShouldNotTouchAPlayerWhoAlreadyJoined() {
            PreparedLogin login = lifecycle.loadedLogin(player);
            logins.join(player);

            logins.abandonPending(login);

            assertThat(quests.isUnloaded()).isFalse();
            assertThat(lifecycle.coordinator.isOnline(player)).isTrue();
        }
    }

    @Nested
    class Join {

        @Test
        void join_ShouldContinueTheLoadedLogin() {
            lifecycle.loadedLogin(player);

            assertThat(logins.join(player)).isTrue();
            lifecycle.scheduler.runPlayerTasks();

            assertThat(lifecycle.readiness(player)).isEqualTo(READY);
        }

        @Test
        void join_ShouldFail_WithoutAPreLogin() {
            assertThat(logins.join(player)).isFalse();
        }

        @Test
        void loadedLogin_ShouldBeAbandoned_WhenNoJoinFollowsWithinTheGracePeriod() {
            lifecycle.loadedLogin(player);

            lifecycle.scheduler.advanceTimeBy(PlayerDataLoader.JOIN_GRACE_PERIOD);

            assertThat(quests.isUnloaded()).isTrue();
            assertThat(logins.join(player)).isFalse();
        }

        @Test
        void gracePeriod_ShouldNotAffectAPlayerWhoJoinedInTime() {
            lifecycle.loadedLogin(player);
            logins.join(player);

            lifecycle.scheduler.advanceTimeBy(PlayerDataLoader.JOIN_GRACE_PERIOD.plus(Duration.ofSeconds(1)));

            assertThat(quests.isUnloaded()).isFalse();
            assertThat(lifecycle.coordinator.isOnline(player)).isTrue();
        }
    }
}
