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
import org.junit.jupiter.api.Test;

class PlayerPreLoginListenerTest extends MockBukkitTestBase {

    private final UUID player = UUID.randomUUID();
    private final PlayerDataLifecycleFixture lifecycle = PlayerDataLifecycleFixture.create();
    private final FakePlayerDataPart quests = lifecycle.quests;
    private final PlayerPreLoginListener listener = new PlayerPreLoginListener(lifecycle.logins);

    @Test
    void preLogin_ShouldLoadTheData_BeforeAllowingTheLogin() {
        var event = connect();

        assertThat(event.getLoginResult()).isEqualTo(Result.ALLOWED);
        assertThat(quests.isLoaded()).isTrue();
    }

    @Test
    void preLogin_ShouldNotLoad_WhenAnotherPluginAlreadyDenied() {
        var event = preLoginEvent();
        event.disallow(Result.KICK_BANNED, Component.text("banned"));

        listener.loadPlayerData(event);

        assertThat(quests.isLoaded()).isFalse();
    }

    @Test
    void preLogin_ShouldDeny_WhenThePlayerIsStillOnline() {
        lifecycle.onlinePlayer(player);

        var event = connect();

        assertDenied(event, PlayerPreLoginListener.ALREADY_ONLINE);
    }

    @Test
    void preLogin_ShouldDenyAndCleanUp_WhenLoadingFails() {
        quests.failNextLoad();

        var event = connect();

        assertDenied(event, PlayerPreLoginListener.LOAD_FAILED);
        assertThat(quests.isUnloaded()).isTrue();
    }

    @Test
    void preLogin_ShouldDeny_WhenLoadingTimesOut() {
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
        new PlayerPreLoginListener(timingOut).loadPlayerData(event);

        assertDenied(event, PlayerPreLoginListener.LOAD_TIMED_OUT);
    }

    @Test
    void preLogin_ShouldUnloadEverything_WhenNoJoinFollowsTheLoad() {
        connect();

        lifecycle.scheduler.advanceTimeBy(PlayerDataLoader.JOIN_GRACE_PERIOD);

        assertThat(quests.isUnloaded()).isTrue();
        assertThat(lifecycle.skills.isUnloaded()).isTrue();
        assertThat(lifecycle.logins.join(player)).isFalse();
    }

    @Test
    void preLogin_ShouldKeepTheLoadedData_WhenTheLoginStaysAllowed() {
        connect();

        assertThat(quests.isUnloaded()).isFalse();
        assertThat(lifecycle.logins.join(player)).isTrue();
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
