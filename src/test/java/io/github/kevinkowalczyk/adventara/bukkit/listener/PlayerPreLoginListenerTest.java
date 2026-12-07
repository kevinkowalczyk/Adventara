package io.github.kevinkowalczyk.adventara.bukkit.listener;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.testsupport.FakePlayerDataPart;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerDataLifecycleFixture;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.net.InetAddress;
import java.time.Duration;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent.Result;
import org.junit.jupiter.api.Test;

class PlayerPreLoginListenerTest extends MockBukkitTestBase {

    private final UUID player = UUID.randomUUID();
    private final PlayerDataLifecycleFixture lifecycle = PlayerDataLifecycleFixture.create();
    private final FakePlayerDataPart quests = lifecycle.quests;
    private final PlayerPreLoginListener listener =
            new PlayerPreLoginListener(lifecycle.logins, Duration.ofMillis(50));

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
    void preLogin_ShouldDenyAndCleanUp_WhenLoadingTakesTooLong() {
        FakePlayerDataPart.HeldLoad slowQuests = quests.holdNextLoad();

        var event = connect();
        slowQuests.complete();

        assertDenied(event, PlayerPreLoginListener.LOAD_TIMED_OUT);
        assertThat(quests.isLoaded()).as("the late result is discarded").isFalse();
        assertThat(quests.isUnloaded()).isTrue();
    }

    @Test
    void preLogin_ShouldDeny_WhenTheWaitingThreadIsInterrupted() {
        quests.holdNextLoad();
        Thread.currentThread().interrupt();

        var event = connect();

        assertThat(Thread.interrupted()).as("interrupt flag is restored").isTrue();
        assertDenied(event, PlayerPreLoginListener.LOAD_FAILED);
    }

    @Test
    void preLogin_ShouldGiveUpTheLoadedData_WhenALaterListenerDenies() {
        var event = preLoginEvent();
        listener.loadPlayerData(event);

        event.disallow(Result.KICK_WHITELIST, Component.text("not whitelisted"));
        listener.releaseDeniedLogin(event);

        assertThat(quests.isUnloaded()).isTrue();
        assertThat(lifecycle.logins.join(player)).isFalse();
    }

    @Test
    void preLogin_ShouldKeepTheLoadedData_WhenTheLoginStaysAllowed() {
        connect();

        assertThat(quests.isUnloaded()).isFalse();
        assertThat(lifecycle.logins.join(player)).isTrue();
    }

    /** Runs both handlers like Paper does: HIGHEST, then MONITOR. */
    private AsyncPlayerPreLoginEvent connect() {
        var event = preLoginEvent();
        listener.loadPlayerData(event);
        listener.releaseDeniedLogin(event);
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
