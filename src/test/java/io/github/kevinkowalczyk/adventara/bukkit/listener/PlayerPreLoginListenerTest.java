package io.github.kevinkowalczyk.adventara.bukkit.listener;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.playerdata.application.model.LoginResult;
import io.github.kevinkowalczyk.adventara.playerdata.application.port.inbound.PlayerLoginUseCase;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataLoader;
import io.github.kevinkowalczyk.adventara.testsupport.FakePlayerDataPart;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerDataLifecycleFixture;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.net.InetAddress;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent.Result;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class PlayerPreLoginListenerTest extends MockBukkitTestBase {

    private final UUID player = UUID.randomUUID();
    private final PlayerDataLifecycleFixture lifecycle = PlayerDataLifecycleFixture.create();
    private final FakePlayerDataPart quests = lifecycle.quests;
    private final PlayerPreLoginListener listener = new PlayerPreLoginListener(lifecycle.logins);

    @Nested
    class Allowed {

        @Test
        void loadsTheDataBeforeAllowingTheLogin() {
            // Act
            var event = connect();

            // Assert
            assertThat(event.getLoginResult()).isEqualTo(Result.ALLOWED);
            assertThat(quests.isLoaded()).isTrue();
        }
    }

    @Nested
    class Denied {

        @Test
        void doesNotLoadWhenAnotherPluginAlreadyDenied() {
            // Arrange
            var event = preLoginEvent();
            event.disallow(Result.KICK_BANNED, Component.text("banned"));

            // Act
            listener.loadPlayerData(event);

            // Assert
            assertThat(quests.isLoaded()).isFalse();
        }

        @Test
        void deniesWhenThePlayerIsStillOnline() {
            // Arrange
            lifecycle.onlinePlayer(player);

            // Act
            var event = connect();

            // Assert
            assertDenied(event, PlayerPreLoginListener.ALREADY_ONLINE);
        }

        @Test
        void deniesAndCleansUpWhenLoadingFails() {
            // Arrange
            quests.failNextLoad();

            // Act
            var event = connect();

            // Assert
            assertDenied(event, PlayerPreLoginListener.LOAD_FAILED);
            assertThat(quests.isUnloaded()).isTrue();
        }

        @Test
        void deniesWhenLoadingTimesOut() {
            // Arrange
            PlayerLoginUseCase timingOut = new PlayerLoginUseCase() {
                @Override
                public LoginResult loadBeforeJoin(UUID player) {
                    return LoginResult.TIMED_OUT;
                }

                @Override
                public boolean join(UUID player) {
                    return false;
                }
            };
            var event = preLoginEvent();

            // Act
            new PlayerPreLoginListener(timingOut).loadPlayerData(event);

            // Assert
            assertDenied(event, PlayerPreLoginListener.LOAD_TIMED_OUT);
        }
    }

    @Nested
    class JoinGrace {

        @Test
        void unloadsEverythingWhenNoJoinFollowsTheLoad() {
            // Arrange
            connect();

            // Act
            lifecycle.scheduler.advanceTimeBy(PlayerDataLoader.JOIN_GRACE_PERIOD);

            // Assert
            assertThat(quests.isUnloaded()).isTrue();
            assertThat(lifecycle.skills.isUnloaded()).isTrue();
            assertThat(lifecycle.logins.join(player)).isFalse();
        }

        @Test
        void keepsTheLoadedDataWhenTheLoginStaysAllowed() {
            // Arrange
            connect();

            // Assert
            assertThat(quests.isUnloaded()).isFalse();
            assertThat(lifecycle.logins.join(player)).isTrue();
        }
    }

    /** Runs the HIGHEST handler like Paper does for an allowed login. */
    private AsyncPlayerPreLoginEvent connect() {
        var event = preLoginEvent();
        listener.loadPlayerData(event);
        return event;
    }

    @SuppressWarnings("deprecation")
    private AsyncPlayerPreLoginEvent preLoginEvent() {
        return new AsyncPlayerPreLoginEvent("Steve", InetAddress.getLoopbackAddress(), player);
    }

    private static void assertDenied(AsyncPlayerPreLoginEvent event, Component message) {
        assertThat(event.getLoginResult()).isEqualTo(Result.KICK_OTHER);
        assertThat(event.kickMessage()).isEqualTo(message);
    }
}
