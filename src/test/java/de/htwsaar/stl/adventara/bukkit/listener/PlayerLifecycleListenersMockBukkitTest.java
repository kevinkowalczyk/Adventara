package de.htwsaar.stl.adventara.bukkit.listener;

import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerJoinedEvent;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerLeftEvent;
import de.htwsaar.stl.adventara.testsupport.RecordingDomainEventPublisher;
import de.htwsaar.stl.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.junit.jupiter.api.Test;

class PlayerLifecycleListenersMockBukkitTest extends MockBukkitTestBase {
    @Test
    void joinAndQuitPublishOnlyDetachedPlayerIdentityEvents() {
        var player = server.addPlayer();
        var publisher = new RecordingDomainEventPublisher();
        server.getPluginManager().registerEvents(new PlayerJoinListener(publisher), plugin);
        server.getPluginManager().registerEvents(new PlayerQuitListener(publisher), plugin);

        server.getPluginManager().callEvent(new PlayerJoinEvent(player, net.kyori.adventure.text.Component.empty()));
        server.getPluginManager().callEvent(new PlayerQuitEvent(player, net.kyori.adventure.text.Component.empty()));

        assertThat(publisher.eventsOf(PlayerJoinedEvent.class))
                .extracting(PlayerJoinedEvent::getPlayer).containsExactly(player.getUniqueId());
        assertThat(publisher.eventsOf(PlayerLeftEvent.class))
                .extracting(PlayerLeftEvent::getPlayer).containsExactly(player.getUniqueId());
    }
}
