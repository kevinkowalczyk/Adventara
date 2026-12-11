package io.github.kevinkowalczyk.adventara.bukkit.wayfinding;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.bukkit.actionbar.ActionbarArbiter;
import io.github.kevinkowalczyk.adventara.bukkit.actionbar.ActionbarBlocker;
import io.github.kevinkowalczyk.adventara.bukkit.gui.guidance.GuidanceDisplaySnapshot;
import io.github.kevinkowalczyk.adventara.shared.domain.events.GuidanceDisplayStatusChangedEvent;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingDomainEventPublisher;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;

class WayfinderServiceMockBukkitTest extends MockBukkitTestBase {


    private PlayerMock player;
    private RecordingDomainEventPublisher events;
    private AtomicLong nanoTime;
    private WayfinderService wayfinder;

    @BeforeEach
    void setUp() {
        player = addSchedulingPlayer();
        events = new RecordingDomainEventPublisher();
        nanoTime = new AtomicLong();
        DefaultListableBeanFactory beans = new DefaultListableBeanFactory();
        ActionbarArbiter arbiter = new ActionbarArbiter(beans.getBeanProvider(ActionbarBlocker.class));
        wayfinder = new WayfinderService(plugin, arbiter, events, nanoTime::get);
        server.getPluginManager().registerEvents(wayfinder, plugin);
    }

    @Nested
    class Start {

        @Test
        void showsTheActionbarAndPublishesOnlyWhenTheSnapshotChanges() {
            // Arrange
            Location origin = player.getLocation().clone();
            WayfindingTarget target = new WayfindingTarget(
                    player.getWorld().getName(), origin.getX() + 40.0, origin.getZ());
            wayfinder.startWayfinding(player, target, "Market");

            // Assert
            assertThat(wayfinder.status(player.getUniqueId())).isEmpty();

            // Act
            server.getScheduler().performTicks(1);

            // Assert
            String actionBar = PlainTextComponentSerializer.plainText()
                    .serialize(player.nextActionBar());
            GuidanceDisplaySnapshot initialSnapshot =
                    wayfinder.status(player.getUniqueId()).orElseThrow();
            assertThat(actionBar).contains("Market");
            assertThat(initialSnapshot.sidebarLine()).contains("m");
            assertThat(events.eventsOf(GuidanceDisplayStatusChangedEvent.class)).hasSize(1);

            // Act
            player.teleport(origin.clone().add(10.0, 0.0, 0.0));
            server.getScheduler().performTicks(20);

            // Assert
            GuidanceDisplaySnapshot movedSnapshot = wayfinder.status(player.getUniqueId()).orElseThrow();
            assertThat(movedSnapshot).isNotEqualTo(initialSnapshot);
            assertThat(events.eventsOf(GuidanceDisplayStatusChangedEvent.class)).hasSize(2);

            // Act
            server.getScheduler().performTicks(20);

            // Assert
            assertThat(wayfinder.status(player.getUniqueId())).contains(movedSnapshot);
            assertThat(events.eventsOf(GuidanceDisplayStatusChangedEvent.class)).hasSize(2);
        }

        @Test
        void startingTheSameTargetStopsAndClearsItsSnapshot() {
            // Arrange
            WayfindingTarget target = targetAheadOfPlayer(40.0);
            wayfinder.startWayfinding(player, target, "Market");
            server.getScheduler().performTicks(1);
            player.nextActionBar();

            // Act
            wayfinder.startWayfinding(player, target, "Market");
            server.getScheduler().performTicks(1);

            // Assert
            assertThat(wayfinder.status(player.getUniqueId())).isEmpty();
            assertThat(PlainTextComponentSerializer.plainText().serialize(player.nextActionBar()))
                    .isEqualTo("Wayfinding stopped");
            assertThat(events.eventsOf(GuidanceDisplayStatusChangedEvent.class)).hasSize(2);
        }
    }

    @Nested
    class Arrival {

        @Test
        void withinTheArrivalRadiusShowsArrivalWithoutKeepingASnapshot() {
            // Arrange
            Location origin = player.getLocation().clone();
            WayfindingTarget target = new WayfindingTarget(
                    player.getWorld().getName(), origin.getX() + 4.0, origin.getZ());

            // Act
            wayfinder.startWayfinding(player, target, "Market");
            server.getScheduler().performTicks(1);

            // Assert
            String actionBar = PlainTextComponentSerializer.plainText()
                    .serialize(player.nextActionBar());
            assertThat(actionBar).isEqualTo("You have arrived");
            assertThat(wayfinder.status(player.getUniqueId())).isEmpty();
            assertThat(events.eventsOf(GuidanceDisplayStatusChangedEvent.class)).isEmpty();
        }

        @Test
        void reachingTheDestinationShowsArrivalAndClearsTheExistingSnapshot() {
            // Arrange
            Location origin = player.getLocation().clone();
            WayfindingTarget target = new WayfindingTarget(
                    player.getWorld().getName(), origin.getX() + 40.0, origin.getZ());
            wayfinder.startWayfinding(player, target, "Market");
            server.getScheduler().performTicks(1);
            player.nextActionBar();
            player.teleport(origin.clone().add(36.0, 0.0, 0.0));

            // Act
            server.getScheduler().performTicks(20);

            // Assert
            assertThat(wayfinder.status(player.getUniqueId())).isEmpty();
            assertThat(PlainTextComponentSerializer.plainText().serialize(player.nextActionBar()))
                    .isEqualTo("You have arrived");
            assertThat(events.eventsOf(GuidanceDisplayStatusChangedEvent.class)).hasSize(2);
        }
    }

    @Nested
    class Timeout {

        @Test
        void activeRouteAt119SecondsStillHasItsSnapshot() {
            // Arrange
            wayfinder.startWayfinding(player, targetAheadOfPlayer(40.0), "Market");
            server.getScheduler().performTicks(1);
            nanoTime.set(Duration.ofSeconds(119).toNanos());

            // Act
            server.getScheduler().performTicks(20);

            // Assert
            assertThat(wayfinder.status(player.getUniqueId())).isPresent();
            assertThat(events.eventsOf(GuidanceDisplayStatusChangedEvent.class)).hasSize(1);
        }

        @Test
        void after120SecondsEndsTheRoute() {
            // Arrange
            wayfinder.startWayfinding(player, targetAheadOfPlayer(40.0), "Market");
            server.getScheduler().performTicks(1);
            player.nextActionBar();
            nanoTime.set(Duration.ofSeconds(120).toNanos());

            // Act
            server.getScheduler().performTicks(20);

            // Assert
            assertThat(wayfinder.status(player.getUniqueId())).isEmpty();
            assertThat(events.eventsOf(GuidanceDisplayStatusChangedEvent.class)).hasSize(2);
        }
    }

    @Nested
    class RouteEnds {

        @Test
        void changingWorldEndsTheActiveRouteAndClearsItsSnapshot() {
            // Arrange
            wayfinder.startWayfinding(player, targetAheadOfPlayer(40.0), "Market");
            server.getScheduler().performTicks(1);
            player.nextActionBar();
            World previousWorld = player.getWorld();
            World changedWorld = server.addSimpleWorld("changed-world");
            player.teleport(new Location(changedWorld, 0.0, 70.0, 0.0));
            PlayerChangedWorldEvent event = new PlayerChangedWorldEvent(player, previousWorld);

            // Act
            server.getPluginManager().callEvent(event);

            // Assert
            assertThat(wayfinder.status(player.getUniqueId())).isEmpty();
            assertThat(events.eventsOf(GuidanceDisplayStatusChangedEvent.class)).hasSize(2);
        }

        @Test
        void quittingEndsTheActiveRouteAndClearsItsSnapshot() {
            // Arrange
            wayfinder.startWayfinding(player, targetAheadOfPlayer(40.0), "Market");
            server.getScheduler().performTicks(1);
            player.nextActionBar();

            // Act
            boolean disconnected = player.disconnect();

            // Assert
            assertThat(disconnected).isTrue();
            assertThat(wayfinder.status(player.getUniqueId())).isEmpty();
            assertThat(events.eventsOf(GuidanceDisplayStatusChangedEvent.class)).hasSize(2);
        }
    }

    private WayfindingTarget targetAheadOfPlayer(double distance) {
        Location location = player.getLocation();
        return new WayfindingTarget(
                player.getWorld().getName(), location.getX() + distance, location.getZ());
    }
}
