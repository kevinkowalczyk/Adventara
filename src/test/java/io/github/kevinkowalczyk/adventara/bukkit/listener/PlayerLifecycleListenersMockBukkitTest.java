package io.github.kevinkowalczyk.adventara.bukkit.listener;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerJoinedEvent;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerLeftEvent;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerDataLifecycleFixture;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingDomainEventPublisher;
import io.github.kevinkowalczyk.adventara.testsupport.TestPlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import net.kyori.adventure.text.Component;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class PlayerLifecycleListenersMockBukkitTest extends MockBukkitTestBase {

    private final PlayerDataLifecycleFixture lifecycle = PlayerDataLifecycleFixture.create();
    private final RecordingDomainEventPublisher publisher = new RecordingDomainEventPublisher();
    private PlayerMock player;

    @BeforeEach
    void registerListeners() {
        player = server.addPlayer();
        server.getPluginManager().registerEvents(
                new PlayerJoinListener(lifecycle.logins, publisher, new TestPlatformTaskScheduler()), plugin);
        server.getPluginManager().registerEvents(new PlayerQuitListener(publisher), plugin);
    }

    @Nested
    class JoinAndQuit {

        @Test
        void publishOnlyDetachedPlayerIdentityEvents() {
            // Arrange
            lifecycle.loadedLogin(player.getUniqueId());

            // Act
            join();
            server.getPluginManager().callEvent(new PlayerQuitEvent(player, Component.empty()));

            // Assert
            assertThat(publisher.eventsOf(PlayerJoinedEvent.class))
                    .extracting(PlayerJoinedEvent::getPlayer).containsExactly(player.getUniqueId());
            assertThat(publisher.eventsOf(PlayerLeftEvent.class))
                    .extracting(PlayerLeftEvent::getPlayer).containsExactly(player.getUniqueId());
        }
    }

    @Nested
    class Join {

        @Test
        void continuesTheLoginLoadedDuringPreLogin() {
            // Arrange
            lifecycle.loadedLogin(player.getUniqueId());

            // Act
            join();

            // Assert
            assertThat(lifecycle.coordinator.currentSession(player.getUniqueId())).isPresent();
        }

        @Test
        void kicksThePlayerWhenNoDataWasLoaded() {
            // Act
            join();

            // Assert
            assertThat(player.isOnline()).isFalse();
            assertThat(publisher.eventsOf(PlayerJoinedEvent.class)).isEmpty();
        }
    }

    private void join() {
        server.getPluginManager().callEvent(new PlayerJoinEvent(player, Component.empty()));
    }
}
