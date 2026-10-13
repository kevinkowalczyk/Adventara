package de.htwsaar.stl.adventara.encounters.bukkit.bossbar;

import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.encounters.domain.events.EncounterSessionLifecycleEvent;
import de.htwsaar.stl.adventara.encounters.domain.model.session.EncounterSession;
import de.htwsaar.stl.adventara.encounters.domain.model.session.EncounterSessionState;
import de.htwsaar.stl.adventara.encounters.domain.model.session.EncounterWaveProgress;
import de.htwsaar.stl.adventara.testsupport.InMemoryEncounterSessionQuery;
import de.htwsaar.stl.adventara.testsupport.RecordingDomainEventSubscriptions;
import de.htwsaar.stl.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.event.player.PlayerQuitEvent;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

class EncounterBossBarControllerMockBukkitTest extends MockBukkitTestBase {
    private static EncounterSession session(UUID sessionId, UUID playerId, EncounterSessionState state,
                                            EncounterWaveProgress progress) {
        return new EncounterSession(sessionId, playerId, "guide", "forest", state, Set.of(), progress);
    }

    @Test
    void reservedSessionShowsAndRefreshesWaveProgress() {
        var player = server.addPlayer();
        var subscriptions = new RecordingDomainEventSubscriptions();
        var query = new InMemoryEncounterSessionQuery();
        UUID sessionId = UUID.randomUUID();
        EncounterSession waiting = session(sessionId, player.getUniqueId(), EncounterSessionState.WAITING,
                new EncounterWaveProgress(2, 4, 3, 8, 4));
        query.put(waiting);
        var controller = new EncounterBossBarController(subscriptions, plugin, query);
        controller.registerEventHandlers();

        controller.onSessionLifecycle(new EncounterSessionLifecycleEvent(
                waiting, EncounterSessionLifecycleEvent.Type.RESERVED));
        server.getScheduler().performTicks(1);

        assertThat(subscriptions.registered()).containsExactly(controller);
        assertThat(player.getBossBars()).hasSize(1);
        BossBar bar = player.getBossBars().iterator().next();
        assertThat(PlainTextComponentSerializer.plainText().serialize(bar.name())).contains("Wave 2/4 starts in 4s");
        assertThat(bar.progress()).isEqualTo(0.5f);

        EncounterSession updated = session(sessionId, player.getUniqueId(), EncounterSessionState.WAITING,
                new EncounterWaveProgress(2, 4, 3, 8, 2));
        query.put(updated);
        server.getScheduler().performTicks(6);
        assertThat(PlainTextComponentSerializer.plainText().serialize(bar.name())).contains("starts in 2s");

    }

    @Disabled("MockBukkit: PaperScheduledTask.cancel is unimplemented")
    @Test
    void releaseHidesTheBossBarAndCancelsRefresh() {
        var player = server.addPlayer();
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

        controller.onSessionLifecycle(new EncounterSessionLifecycleEvent(
                reserved, EncounterSessionLifecycleEvent.Type.RELEASED));
        server.getScheduler().performTicks(1);

        assertThat(player.getBossBars()).isEmpty();
    }

    @Disabled("MockBukkit: PaperScheduledTask.cancel is unimplemented")
    @Test
    void quitRemovesItsRenderedBossBarAndCancelsRefresh() {
        var player = server.addPlayer();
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

        server.getPluginManager().callEvent(new PlayerQuitEvent(player, net.kyori.adventure.text.Component.empty()));

        assertThat(player.getBossBars()).isEmpty();
        controller.destroy();
    }
}
