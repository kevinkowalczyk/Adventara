package de.htwsaar.stl.adventara.bukkit.wayfinding;

import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.bukkit.actionbar.ActionbarArbiter;
import de.htwsaar.stl.adventara.bukkit.actionbar.ActionbarBlocker;
import de.htwsaar.stl.adventara.bukkit.gui.guidance.GuidanceDisplaySnapshot;
import de.htwsaar.stl.adventara.shared.domain.events.GuidanceDisplayStatusChangedEvent;
import de.htwsaar.stl.adventara.testsupport.RecordingDomainEventPublisher;
import de.htwsaar.stl.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;

class WayfinderServiceMockBukkitTest extends MockBukkitTestBase {

    private static final String MOCKBUKKIT_CANCEL_LIMITATION =
            "MockBukkit: PaperScheduledTask.cancel() in 4.117.0 throws "
                    + "UnimplementedOperationException";

    private PlayerMock player;
    private RecordingDomainEventPublisher events;
    private AtomicLong nanoTime;
    private WayfinderService wayfinder;

    @BeforeEach
    void setUp() {
        player = server.addPlayer();
        events = new RecordingDomainEventPublisher();
        nanoTime = new AtomicLong();
        DefaultListableBeanFactory beans = new DefaultListableBeanFactory();
        ActionbarArbiter arbiter = new ActionbarArbiter(beans.getBeanProvider(ActionbarBlocker.class));
        wayfinder = new WayfinderService(plugin, arbiter, events, nanoTime::get);
        server.getPluginManager().registerEvents(wayfinder, plugin);
    }

    @Test
    void start_ShouldShowActionbarAndPublishOnlyWhenTheSnapshotChanges() {
        Location origin = player.getLocation().clone();
        WayfindingTarget target = new WayfindingTarget(
                player.getWorld().getName(), origin.getX() + 40.0, origin.getZ());

        wayfinder.startWayfinding(player, target, "Market");

        assertThat(wayfinder.status(player.getUniqueId())).isEmpty();
        server.getScheduler().performTicks(1);

        String actionBar = PlainTextComponentSerializer.plainText()
                .serialize(player.nextActionBar());
        GuidanceDisplaySnapshot initialSnapshot =
                wayfinder.status(player.getUniqueId()).orElseThrow();
        assertThat(actionBar).contains("Market");
        assertThat(initialSnapshot.sidebarLine()).contains("m");
        assertThat(events.eventsOf(GuidanceDisplayStatusChangedEvent.class)).hasSize(1);

        player.teleport(origin.clone().add(10.0, 0.0, 0.0));
        server.getScheduler().performTicks(20);

        GuidanceDisplaySnapshot movedSnapshot = wayfinder.status(player.getUniqueId()).orElseThrow();
        assertThat(movedSnapshot).isNotEqualTo(initialSnapshot);
        assertThat(events.eventsOf(GuidanceDisplayStatusChangedEvent.class)).hasSize(2);

        server.getScheduler().performTicks(20);

        assertThat(wayfinder.status(player.getUniqueId())).contains(movedSnapshot);
        assertThat(events.eventsOf(GuidanceDisplayStatusChangedEvent.class)).hasSize(2);
    }

    @Test
    void startWithinArrivalRadius_ShouldShowArrivalWithoutKeepingASnapshot() {
        Location origin = player.getLocation().clone();
        WayfindingTarget target = new WayfindingTarget(
                player.getWorld().getName(), origin.getX() + 4.0, origin.getZ());

        wayfinder.startWayfinding(player, target, "Market");
        server.getScheduler().performTicks(1);

        String actionBar = PlainTextComponentSerializer.plainText()
                .serialize(player.nextActionBar());
        assertThat(actionBar).isEqualTo("You have arrived");
        assertThat(wayfinder.status(player.getUniqueId())).isEmpty();
        assertThat(events.eventsOf(GuidanceDisplayStatusChangedEvent.class)).isEmpty();
    }

    @Test
    void activeRouteAt119Seconds_ShouldStillHaveItsSnapshot() {
        wayfinder.startWayfinding(player, targetAheadOfPlayer(40.0), "Market");
        server.getScheduler().performTicks(1);
        nanoTime.set(Duration.ofSeconds(119).toNanos());

        server.getScheduler().performTicks(20);

        assertThat(wayfinder.status(player.getUniqueId())).isPresent();
        assertThat(events.eventsOf(GuidanceDisplayStatusChangedEvent.class)).hasSize(1);
    }

    @Test
    @Disabled(MOCKBUKKIT_CANCEL_LIMITATION)
    void startingTheSameTarget_ShouldStopAndClearItsSnapshot() {
        WayfindingTarget target = targetAheadOfPlayer(40.0);
        wayfinder.startWayfinding(player, target, "Market");
        server.getScheduler().performTicks(1);
        player.nextActionBar();

        wayfinder.startWayfinding(player, target, "Market");
        server.getScheduler().performTicks(1);

        assertThat(wayfinder.status(player.getUniqueId())).isEmpty();
        assertThat(PlainTextComponentSerializer.plainText().serialize(player.nextActionBar()))
                .isEqualTo("Wayfinding stopped");
        assertThat(events.eventsOf(GuidanceDisplayStatusChangedEvent.class)).hasSize(2);
    }

    @Test
    @Disabled(MOCKBUKKIT_CANCEL_LIMITATION)
    void reachingTheDestination_ShouldShowArrivalAndClearTheExistingSnapshot() {
        Location origin = player.getLocation().clone();
        WayfindingTarget target = new WayfindingTarget(
                player.getWorld().getName(), origin.getX() + 40.0, origin.getZ());
        wayfinder.startWayfinding(player, target, "Market");
        server.getScheduler().performTicks(1);
        player.nextActionBar();
        player.teleport(origin.clone().add(36.0, 0.0, 0.0));

        server.getScheduler().performTicks(20);

        assertThat(wayfinder.status(player.getUniqueId())).isEmpty();
        assertThat(PlainTextComponentSerializer.plainText().serialize(player.nextActionBar()))
                .isEqualTo("You have arrived");
        assertThat(events.eventsOf(GuidanceDisplayStatusChangedEvent.class)).hasSize(2);
    }

    @Test
    @Disabled(MOCKBUKKIT_CANCEL_LIMITATION)
    void changingWorld_ShouldEndTheActiveRouteAndClearItsSnapshot() {
        wayfinder.startWayfinding(player, targetAheadOfPlayer(40.0), "Market");
        server.getScheduler().performTicks(1);
        player.nextActionBar();
        World previousWorld = player.getWorld();
        World changedWorld = server.addSimpleWorld("changed-world");
        player.teleport(new Location(changedWorld, 0.0, 70.0, 0.0));
        PlayerChangedWorldEvent event = new PlayerChangedWorldEvent(player, previousWorld);

        server.getPluginManager().callEvent(event);

        assertThat(wayfinder.status(player.getUniqueId())).isEmpty();
        assertThat(events.eventsOf(GuidanceDisplayStatusChangedEvent.class)).hasSize(2);
    }

    @Test
    @Disabled(MOCKBUKKIT_CANCEL_LIMITATION)
    void quitting_ShouldEndTheActiveRouteAndClearItsSnapshot() {
        wayfinder.startWayfinding(player, targetAheadOfPlayer(40.0), "Market");
        server.getScheduler().performTicks(1);
        player.nextActionBar();

        assertThat(player.disconnect()).isTrue();

        assertThat(wayfinder.status(player.getUniqueId())).isEmpty();
        assertThat(events.eventsOf(GuidanceDisplayStatusChangedEvent.class)).hasSize(2);
    }

    @Test
    @Disabled(MOCKBUKKIT_CANCEL_LIMITATION)
    void timeoutAfter120Seconds_ShouldEndTheRoute() {
        wayfinder.startWayfinding(player, targetAheadOfPlayer(40.0), "Market");
        server.getScheduler().performTicks(1);
        player.nextActionBar();
        nanoTime.set(Duration.ofSeconds(120).toNanos());

        server.getScheduler().performTicks(20);

        assertThat(wayfinder.status(player.getUniqueId())).isEmpty();
        assertThat(events.eventsOf(GuidanceDisplayStatusChangedEvent.class)).hasSize(2);
    }

    private WayfindingTarget targetAheadOfPlayer(double distance) {
        Location location = player.getLocation();
        return new WayfindingTarget(
                player.getWorld().getName(), location.getX() + distance, location.getZ());
    }
}
