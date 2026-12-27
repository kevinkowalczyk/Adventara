package io.github.kevinkowalczyk.adventara.quest.bukkit.listener;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.LocationVisitTracker;
import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldPosition;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class QuestLocationProgressListenerMockBukkitTest extends MockBukkitTestBase {

    private LocationVisitTracker visits;
    private QuestLocationProgressListener listener;
    private PlayerMock player;
    private World world;
    private World nether;

    @BeforeEach
    void setUpListener() {
        visits = mock(LocationVisitTracker.class);
        listener = new QuestLocationProgressListener(visits);
        world = server.addSimpleWorld("world");
        nether = server.addSimpleWorld("world_nether");
        player = server.addPlayer("Scout");
        player.setLocation(new Location(world, 0.5, 64, 0.5));
        when(visits.hasOpenObjectives(player.getUniqueId())).thenReturn(true);
    }

    @Nested
    class Movement {

        @Test
        void ignoresHeadTurnsAndSubBlockMovement() {
            // Arrange
            Location from = new Location(world, 10.2, 64, 20.2, 0f, 0f);
            Location to = new Location(world, 10.8, 64, 20.8, 90f, 15f);
            PlayerMoveEvent event = new PlayerMoveEvent(player, from, to);

            // Act
            listener.onPlayerMove(event);

            // Assert
            verify(visits, never()).recordArrival(any(), any());
        }

        @Test
        void forwardsBlockChangingMoveForPlayersWithOpenObjectives() {
            // Arrange
            Location from = new Location(world, 99.5, 64, -50.5);
            Location to = new Location(world, 100.5, 64, -50.5);
            PlayerMoveEvent event = new PlayerMoveEvent(player, from, to);

            // Act
            listener.onPlayerMove(event);

            // Assert
            verify(visits).recordArrival(player.getUniqueId(), new WorldPosition("world", 100.5, -50.5));
        }

        @Test
        void skipsPlayersWithoutOpenObjectives() {
            // Arrange
            when(visits.hasOpenObjectives(player.getUniqueId())).thenReturn(false);
            PlayerMoveEvent event = new PlayerMoveEvent(
                    player, new Location(world, 0, 64, 0), new Location(world, 100, 64, -50));

            // Act
            listener.onPlayerMove(event);

            // Assert
            verify(visits, never()).recordArrival(any(), any());
        }

        @Test
        void ignoresCancelledEventsThroughBukkitDispatch() {
            // Arrange
            server.getPluginManager().registerEvents(listener, plugin);
            PlayerMoveEvent cancelledMove = new PlayerMoveEvent(
                    player, new Location(world, 0, 64, 0), new Location(world, 100, 64, -50));
            cancelledMove.setCancelled(true);
            PlayerTeleportEvent cancelledTeleport = new PlayerTeleportEvent(
                    player, new Location(world, 0, 64, 0), new Location(world, 100, 64, -50));
            cancelledTeleport.setCancelled(true);

            // Act
            server.getPluginManager().callEvent(cancelledMove);
            server.getPluginManager().callEvent(cancelledTeleport);

            // Assert
            verify(visits, never()).recordArrival(any(), any());
        }

        @Test
        void ignoresMoveAndTeleportCancelledByHighestPriorityListener() {
            // Arrange
            server.getPluginManager().registerEvents(listener, plugin);
            server.getPluginManager().registerEvents(new Listener() {
                @EventHandler(priority = EventPriority.HIGHEST)
                public void cancelMove(PlayerMoveEvent event) {
                    event.setCancelled(true);
                }

                @EventHandler(priority = EventPriority.HIGHEST)
                public void cancelTeleport(PlayerTeleportEvent event) {
                    event.setCancelled(true);
                }
            }, plugin);

            // Act
            server.getPluginManager().callEvent(new PlayerMoveEvent(
                    player, new Location(world, 0, 64, 0), new Location(world, 100, 64, -50)));
            server.getPluginManager().callEvent(new PlayerTeleportEvent(
                    player, new Location(world, 0, 64, 0), new Location(world, 100, 64, -50)));

            // Assert
            verify(visits, never()).recordArrival(any(), any());
        }
    }

    @Nested
    class DiscontinuousTravel {

        @Test
        void ignoresPortalEventAloneAndForwardsActualArrivalEvents() {
            // Arrange
            server.getPluginManager().registerEvents(listener, plugin);
            Location teleportTarget = new Location(world, 100, 64, -50);
            Location portalTarget = new Location(nether, 12, 64, -6);
            Location respawnTarget = new Location(world, 105, 70, -48);

            // Act
            server.getPluginManager().callEvent(new PlayerPortalEvent(
                    player, player.getLocation(), portalTarget, PlayerTeleportEvent.TeleportCause.NETHER_PORTAL));

            // Assert
            verify(visits, never()).recordArrival(any(), any());

            // Act
            server.getPluginManager().callEvent(new PlayerTeleportEvent(
                    player, player.getLocation(), teleportTarget));
            player.setLocation(new Location(nether, 20, 64, -10));
            server.getPluginManager().callEvent(new PlayerChangedWorldEvent(player, world));
            server.getPluginManager().callEvent(new PlayerRespawnEvent(player, respawnTarget, false, false));

            // Assert
            verify(visits).recordArrival(player.getUniqueId(), new WorldPosition("world", 100, -50));
            verify(visits).recordArrival(player.getUniqueId(), new WorldPosition("world_nether", 20, -10));
            verify(visits).recordArrival(player.getUniqueId(), new WorldPosition("world", 105, -48));
        }
    }
}
