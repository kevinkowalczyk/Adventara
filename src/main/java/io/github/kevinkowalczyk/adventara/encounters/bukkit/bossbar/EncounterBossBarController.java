package io.github.kevinkowalczyk.adventara.encounters.bukkit.bossbar;

import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterSessionQuery;
import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterSessionLifecycleEvent;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterSession;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterSessionState;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterWaveProgress;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.greenrobot.eventbus.Subscribe;

/** Renders core snapshots using the original player's scheduler for every bossbar operation. */
@Slf4j
@org.springframework.stereotype.Component
@RequiredArgsConstructor
public class EncounterBossBarController implements Listener {

    private final DomainEventSubscriptions eventSubscriptions;
    private static final long REFRESH_INTERVAL_TICKS = 5L;
    private final ConcurrentMap<UUID, View> views = new ConcurrentHashMap<>();
    private final JavaPlugin plugin;
    private final EncounterSessionQuery encounters;

    @PreDestroy
    public synchronized void destroy() {
        eventSubscriptions.unregister(this);
        views.values().forEach(view -> {
            if (view.task != null) {
                view.task.cancel();
            }
            try {
                if (Bukkit.isOwnedByCurrentRegion(view.player)) {
                    view.player.hideBossBar(view.bar);
                } else {
                    view.player.getScheduler().execute(plugin,
                            () -> view.player.hideBossBar(view.bar), null, 1L);
                }
            } catch (RuntimeException unavailableScheduler) {
                log.debug("Cannot hide encounter bossbar during shutdown", unavailableScheduler);
            }
        });
        views.clear();
    }

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public void onSessionLifecycle(EncounterSessionLifecycleEvent event) {
        if (event.type() == EncounterSessionLifecycleEvent.Type.RESERVED) {
            Player player = Bukkit.getPlayer(event.session().playerId());
            if (player != null) {
                player.getScheduler().execute(plugin,
                        () -> showIfActive(player, event.session()), null, 1L);
            }
        } else {
            View view = views.get(event.session().id());
            if (view != null) {
                view.player.getScheduler().execute(plugin, () -> hide(view),
                        () -> views.remove(view.sessionId, view), 1L);
            }
        }
    }

    private void showIfActive(Player player, EncounterSession reserved) {
        // Scheduler callbacks can outlive the reservation or observe a replacement session.
        encounters.findSession(reserved.encounterId())
                .filter(session -> session.id().equals(reserved.id()))
                .ifPresent(session -> show(player, session));
    }

    private void show(Player player, EncounterSession session) {
        BossBar bar = BossBar.bossBar(Component.empty(), 1f,
                BossBar.Color.RED, BossBar.Overlay.PROGRESS);

        View view = new View(player, session.id(), session.encounterId(), bar);
        if (views.putIfAbsent(session.id(), view) != null) {
            return;
        }

        render(view, session);
        player.showBossBar(bar);
        view.task = player.getScheduler().runAtFixedRate(
                plugin,
                task -> refresh(view, task), () -> views.remove(view.sessionId, view),
                1L,
                REFRESH_INTERVAL_TICKS
        );

        if (view.task == null) {
            views.remove(session.id(), view);
        }
    }

    private void refresh(View view, ScheduledTask task) {
        EncounterSession session = encounters.findSession(view.encounterId)
                .filter(current -> current.id().equals(view.sessionId)).orElse(null);
        if (session == null || views.get(view.sessionId) != view) {
            task.cancel();
            hide(view);
            return;
        }
        render(view, session);
    }

    private void hide(View view) {
        if (views.remove(view.sessionId, view)) {
            if (view.task != null) {
                view.task.cancel();
            }
            view.player.hideBossBar(view.bar);
        }
    }

    private void render(View view, EncounterSession session) {
        EncounterWaveProgress wave = session.wave();
        String prefix = "Wave " + wave.number() + "/" + wave.count();
        if (session.state() == EncounterSessionState.STOPPING) {
            update(view.bar, "Cleaning up encounter…", 0f, BossBar.Color.WHITE);
        } else if (session.state() == EncounterSessionState.WAITING
                || wave.secondsUntilSpawn() > 0) {
            float progress = wave.secondsUntilSpawn() / (float) Math.max(1, wave.delaySeconds());
            update(view.bar, prefix + " starts in " + wave.secondsUntilSpawn() + "s",
                    progress, BossBar.Color.BLUE);
        } else if (session.state() == EncounterSessionState.STARTING) {
            update(view.bar, prefix + " • Preparing enemies…", 1f, BossBar.Color.YELLOW);
        } else {
            int remaining = session.entityIds().size();
            update(view.bar,
                    prefix + " • Enemies remaining: " + remaining + "/" + wave.totalEnemies(),
                    remaining / (float) Math.max(1, wave.totalEnemies()), BossBar.Color.RED);
        }
    }

    private void update(BossBar bar, String title, float progress, BossBar.Color color) {
        bar.name(Component.text(title));
        bar.progress(Math.clamp(progress, 0f, 1f));
        bar.color(color);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        views.values().stream().filter(view -> view.player == event.getPlayer()).forEach(view -> {
            views.remove(view.sessionId, view);
            if (view.task != null) {
                view.task.cancel();
            }
            event.getPlayer().hideBossBar(view.bar);
        });
    }

    private static final class View {
        private final Player player;
        private final UUID sessionId;
        private final EncounterId encounterId;
        private final BossBar bar;
        private volatile ScheduledTask task;

        private View(Player player, UUID sessionId, EncounterId encounterId, BossBar bar) {
            this.player = player;
            this.sessionId = sessionId;
            this.encounterId = encounterId;
            this.bar = bar;
        }
    }
}
