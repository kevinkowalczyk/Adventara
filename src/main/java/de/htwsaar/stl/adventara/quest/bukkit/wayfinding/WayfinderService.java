package de.htwsaar.stl.adventara.quest.bukkit.wayfinding;

import de.htwsaar.stl.adventara.bukkit.gui.ActionbarArbiter;
import de.htwsaar.stl.adventara.bukkit.gui.ActionbarPriority;
import de.htwsaar.stl.adventara.bukkit.gui.GuidanceDisplaySnapshot;
import de.htwsaar.stl.adventara.bukkit.gui.GuidanceDisplayStatusChanged;
import de.htwsaar.stl.adventara.bukkit.gui.GuidanceDisplayStatusQuery;
import de.htwsaar.stl.adventara.campaign.application.model.GuidanceLocation;
import de.htwsaar.stl.adventara.dialogue.application.port.inbound.DialogueSessionQuery;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import io.papermc.paper.threadedregions.scheduler.EntityScheduler;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.ObjectProvider;

/** Shows and tracks one short-lived destination for each player. */
@Service
public class WayfinderService implements GuidanceDisplayStatusQuery, Listener {
    private static final long FIRST_UPDATE_TICKS = 1L;
    private static final long UPDATE_PERIOD_TICKS = 20L;
    private static final double ARRIVAL_DISTANCE = 4.0;
    private static final Duration WAYFINDING_TIMEOUT = Duration.ofSeconds(120);

    private final JavaPlugin plugin;
    private final ObjectProvider<DialogueSessionQuery> dialogueSessions;
    private final ActionbarArbiter actionbarArbiter;
    private final DomainEventPublisher eventPublisher;
    private final ConcurrentMap<UUID, ActiveWayfinding> activeRoutes = new ConcurrentHashMap<>();
    private final ConcurrentMap<UUID, GuidanceDisplaySnapshot> displaySnapshots =
            new ConcurrentHashMap<>();

    public WayfinderService(
            JavaPlugin plugin,
            ObjectProvider<DialogueSessionQuery> dialogueSessions,
            ActionbarArbiter actionbarArbiter,
            DomainEventPublisher eventPublisher
    ) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.dialogueSessions = Objects.requireNonNull(dialogueSessions, "dialogueSessions");
        this.actionbarArbiter = Objects.requireNonNull(actionbarArbiter, "actionbarArbiter");
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher");
    }

    /**
     * Starts wayfinding to a location, or toggles it off when the same destination is active.
     * Calls are moved onto the player's entity scheduler before Bukkit state is accessed.
     *
     * @param player player who requested the route
     * @param target destination coordinates and world name
     * @param label short name shown beside the bearing
     */
    public void startWayfinding(Player player, GuidanceLocation target, String label) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(target, "target");
        String checkedLabel = Objects.requireNonNull(label, "label").strip();
        if (checkedLabel.isEmpty()) {
            throw new IllegalArgumentException("label must not be blank");
        }

        player.getScheduler().execute(
                plugin,
                () -> startOnPlayer(player, target, checkedLabel),
                () -> { },
                FIRST_UPDATE_TICKS);
    }

    @Override
    public Optional<GuidanceDisplaySnapshot> status(UUID playerId) {
        UUID checkedPlayerId = Objects.requireNonNull(playerId, "playerId");
        return Optional.ofNullable(displaySnapshots.get(checkedPlayerId));
    }

    @EventHandler
    public void onPlayerChangedWorld(PlayerChangedWorldEvent event) {
        stopWayfinding(event.getPlayer());
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        stopWayfinding(player);
        actionbarArbiter.forget(player.getUniqueId());
    }

    @PreDestroy
    public void cancelAllRoutes() {
        activeRoutes.forEach((playerId, route) -> {
            if (activeRoutes.remove(playerId, route)) {
                cancelTask(route);
            }
        });
        displaySnapshots.clear();
    }

    private void startOnPlayer(Player player, GuidanceLocation target, String label) {
        if (!isCurrentPlayer(player)) {
            return;
        }

        UUID playerId = player.getUniqueId();
        ActiveWayfinding current = activeRoutes.get(playerId);
        if (current != null && current.player == player && current.target.equals(target)) {
            stopRoute(playerId, current, false);
            displayIfAllowed(player, playerId,
                    Component.text(WayfinderTexts.STOPPED, NamedTextColor.GRAY));
            return;
        }
        if (current != null) {
            cancelRoute(playerId, current);
        }

        ActiveWayfinding route = new ActiveWayfinding(
                player,
                target,
                label,
                player.getWorld().getName(),
                System.nanoTime());
        activeRoutes.put(playerId, route);

        update(player, playerId, route);
        if (activeRoutes.get(playerId) != route) {
            return;
        }

        EntityScheduler scheduler = player.getScheduler();
        route.task = scheduler.runAtFixedRate(
                plugin,
                ignored -> update(player, playerId, route),
                () -> clearRetiredPlayer(playerId, route),
                UPDATE_PERIOD_TICKS,
                UPDATE_PERIOD_TICKS);
        if (route.task == null) {
            stopRoute(playerId, route, false);
        }
    }

    private void update(Player player, UUID playerId, ActiveWayfinding route) {
        if (activeRoutes.get(playerId) != route) {
            cancelTask(route);
            return;
        }
        if (!player.isOnline()
                || !player.getWorld().getName().equals(route.startWorld)
                || hasTimedOut(route)) {
            stopRoute(playerId, route, false);
            return;
        }

        if (!route.target.world().equals(player.getWorld().getName())) {
            showSnapshot(playerId, new GuidanceDisplaySnapshot(
                    WayfinderTexts.sidebarWorld(route.target.world())));
            displayIfAllowed(player, playerId, Component.text(
                    WayfinderTexts.forWorld(route.label, route.target.world()),
                    NamedTextColor.GOLD));
            return;
        }

        Location currentLocation = player.getLocation();
        Bearing bearing = Bearing.between(
                currentLocation.getX(),
                currentLocation.getZ(),
                currentLocation.getYaw(),
                route.target.x(),
                route.target.z());
        if (bearing.horizontalDistance() <= ARRIVAL_DISTANCE) {
            stopRoute(playerId, route, true);
            return;
        }

        long roundedDistance = Math.round(bearing.horizontalDistance());
        showSnapshot(playerId, new GuidanceDisplaySnapshot(
                WayfinderTexts.sidebarBearing(bearing.arrow(), roundedDistance)));
        displayIfAllowed(player, playerId, Component.text(
                WayfinderTexts.forBearing(route.label, bearing.arrow(), roundedDistance),
                NamedTextColor.GOLD));
    }

    private void displayIfAllowed(Player player, UUID playerId, Component message) {
        if (dialogueSessions.getObject().isActive(playerId)
                || !actionbarArbiter.tryDisplay(playerId, ActionbarPriority.WAYFINDER)) {
            return;
        }
        if (player.isOnline()) {
            player.sendActionBar(message);
        }
    }

    private boolean isCurrentPlayer(Player player) {
        return player.isOnline()
                && plugin.getServer().getPlayer(player.getUniqueId()) == player;
    }

    private boolean hasTimedOut(ActiveWayfinding route) {
        return System.nanoTime() - route.startedAtNanos >= WAYFINDING_TIMEOUT.toNanos();
    }

    private void stopWayfinding(Player player) {
        UUID playerId = player.getUniqueId();
        ActiveWayfinding route = activeRoutes.get(playerId);
        if (route != null && route.player == player) {
            stopRoute(playerId, route, false);
        }
    }

    private void stopRoute(UUID playerId, ActiveWayfinding route, boolean arrived) {
        if (!activeRoutes.remove(playerId, route)) {
            return;
        }
        cancelTask(route);
        clearSnapshot(playerId);

        if (arrived && route.player.isOnline()) {
            route.player.playSound(
                    route.player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.5f, 1.5f);
            displayIfAllowed(route.player, playerId,
                    Component.text(WayfinderTexts.ARRIVED, NamedTextColor.GREEN));
        }
    }

    private void cancelRoute(UUID playerId, ActiveWayfinding route) {
        if (!activeRoutes.remove(playerId, route)) {
            return;
        }
        cancelTask(route);
    }

    private void cancelTask(ActiveWayfinding route) {
        ScheduledTask task = route.task;
        if (task != null) {
            task.cancel();
        }
    }

    private void showSnapshot(UUID playerId, GuidanceDisplaySnapshot snapshot) {
        GuidanceDisplaySnapshot previous = displaySnapshots.put(playerId, snapshot);
        if (!snapshot.equals(previous)) {
            eventPublisher.publish(new GuidanceDisplayStatusChanged(playerId));
        }
    }

    private void clearSnapshot(UUID playerId) {
        if (displaySnapshots.remove(playerId) != null) {
            eventPublisher.publish(new GuidanceDisplayStatusChanged(playerId));
        }
    }

    private void clearRetiredPlayer(UUID playerId, ActiveWayfinding route) {
        if (activeRoutes.remove(playerId, route)) {
            clearSnapshot(playerId);
        }
    }

    private static final class ActiveWayfinding {
        private final Player player;
        private final GuidanceLocation target;
        private final String label;
        private final String startWorld;
        private final long startedAtNanos;
        private volatile ScheduledTask task;

        private ActiveWayfinding(
                Player player,
                GuidanceLocation target,
                String label,
                String startWorld,
                long startedAtNanos
        ) {
            this.player = player;
            this.target = target;
            this.label = label;
            this.startWorld = startWorld;
            this.startedAtNanos = startedAtNanos;
        }
    }
}
