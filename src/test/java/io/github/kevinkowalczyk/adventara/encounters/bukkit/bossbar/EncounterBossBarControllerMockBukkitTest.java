package io.github.kevinkowalczyk.adventara.encounters.bukkit.bossbar;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterSessionLifecycleEvent;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterSession;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterSessionState;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterWaveProgress;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryEncounterSessionQuery;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingDomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.event.player.PlayerQuitEvent;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class EncounterBossBarControllerMockBukkitTest extends MockBukkitTestBase {
    private static EncounterSession session(UUID sessionId, UUID playerId, EncounterSessionState state,
                                            EncounterWaveProgress progress) {
        return new EncounterSession(sessionId, playerId, NpcId.of("guide"), EncounterId.of("forest"), state, Set.of(), progress);
    }

    @Nested
    class SessionLifecycle {

        @Test
        void reservedSessionShowsAndRefreshesWaveProgress() {
            // Arrange
            var player = addSchedulingPlayer();
            var subscriptions = new RecordingDomainEventSubscriptions();
            var query = new InMemoryEncounterSessionQuery();
            UUID sessionId = UUID.randomUUID();
            EncounterSession waiting = session(sessionId, player.getUniqueId(), EncounterSessionState.WAITING,
                    new EncounterWaveProgress(2, 4, 3, 8, 4));
            query.put(waiting);
            var controller = new EncounterBossBarController(subscriptions, plugin, query);
            controller.registerEventHandlers();

            // Act
            controller.onSessionLifecycle(new EncounterSessionLifecycleEvent(
                    waiting, EncounterSessionLifecycleEvent.Type.RESERVED));
            server.getScheduler().performTicks(1);

            // Assert
            assertThat(subscriptions.registered()).containsExactly(controller);
            assertThat(player.getBossBars()).hasSize(1);
            BossBar bar = player.getBossBars().iterator().next();
            assertThat(PlainTextComponentSerializer.plainText().serialize(bar.name())).contains("Wave 2/4 starts in 4s");
            assertThat(bar.progress()).isEqualTo(0.5f);

            // Arrange
            EncounterSession updated = session(sessionId, player.getUniqueId(), EncounterSessionState.WAITING,
                    new EncounterWaveProgress(2, 4, 3, 8, 2));
            query.put(updated);

            // Act
            server.getScheduler().performTicks(6);

            // Assert
            assertThat(PlainTextComponentSerializer.plainText().serialize(bar.name())).contains("starts in 2s");
        }

        @Test
        void releaseHidesTheBossBarAndCancelsRefresh() {
            // Arrange
            var player = addSchedulingPlayer();
            var query = new InMemoryEncounterSessionQuery();
            UUID sessionId = UUID.randomUUID();
            EncounterSession reserved = session(sessionId, player.getUniqueId(), EncounterSessionState.RUNNING,
                    new EncounterWaveProgress(1, 1, 2, 0, 0));
            query.put(reserved);
            var controller = new EncounterBossBarController(
                    new RecordingDomainEventSubscriptions(), plugin, query);
            controller.onSessionLifecycle(new EncounterSessionLifecycleEvent(
                    reserved, EncounterSessionLifecycleEvent.Type.RESERVED));
            server.getScheduler().performTicks(1);
            assertThat(player.getBossBars()).hasSize(1);

            // Act
            controller.onSessionLifecycle(new EncounterSessionLifecycleEvent(
                    reserved, EncounterSessionLifecycleEvent.Type.RELEASED));
            server.getScheduler().performTicks(1);

            // Assert
            assertThat(player.getBossBars()).isEmpty();
        }
    }

    @Nested
    class PlayerQuit {

        @Test
        void quitRemovesItsRenderedBossBarAndCancelsRefresh() {
            // Arrange
            var player = addSchedulingPlayer();
            var query = new InMemoryEncounterSessionQuery();
            EncounterSession running = session(UUID.randomUUID(), player.getUniqueId(), EncounterSessionState.RUNNING,
                    new EncounterWaveProgress(1, 1, 2, 0, 0));
            query.put(running);
            var controller = new EncounterBossBarController(new RecordingDomainEventSubscriptions(), plugin, query);
            controller.onSessionLifecycle(new EncounterSessionLifecycleEvent(
                    running, EncounterSessionLifecycleEvent.Type.RESERVED));
            server.getScheduler().performTicks(1);
            assertThat(player.getBossBars()).hasSize(1);
            server.getPluginManager().registerEvents(controller, plugin);

            // Act
            server.getPluginManager().callEvent(new PlayerQuitEvent(player, net.kyori.adventure.text.Component.empty()));

            // Assert
            assertThat(player.getBossBars()).isEmpty();
            controller.destroy();
        }
    }
}
