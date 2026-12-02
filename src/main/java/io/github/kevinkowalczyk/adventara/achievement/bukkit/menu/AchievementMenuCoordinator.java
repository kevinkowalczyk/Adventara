package io.github.kevinkowalczyk.adventara.achievement.bukkit.menu;

import io.github.kevinkowalczyk.adventara.PlatformTaskScheduler;
import java.time.Duration;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Coordinates menu identity without depending on Minecraft or Inventory types. */
public final class AchievementMenuCoordinator<M> {
    private final PlatformTaskScheduler scheduler;
    private final Map<UUID, M> menus = new ConcurrentHashMap<>();
    private final Set<M> refreshing =
            Collections.synchronizedSet(Collections.newSetFromMap(new IdentityHashMap<>()));

    private final Set<M> delayedRefreshes =
            Collections.synchronizedSet(Collections.newSetFromMap(new IdentityHashMap<>()));

    public AchievementMenuCoordinator(PlatformTaskScheduler scheduler) {
        this.scheduler = scheduler;
    }

    public void open(UUID playerId, Supplier<M> create, Consumer<M> present) {
        scheduler.executeForPlayer(playerId, () -> {
            M menu = create.get();
            if (menu == null) {
                return;
            }
            M previousMenu = menus.put(playerId, menu);
            if (previousMenu != null) {
                refreshing.remove(previousMenu);
                delayedRefreshes.remove(previousMenu);
            }
            present.accept(menu);
        });
    }

    public void act(UUID playerId, M menu, Consumer<M> action) {
        scheduler.executeForPlayer(playerId, () -> {
            if (menus.get(playerId) == menu) {
                action.accept(menu);
            }
        });
    }

    public void refresh(UUID playerId, M menu, Consumer<M> action) {
        if (menus.get(playerId) != menu || !refreshing.add(menu)) {
            return;
        }
        boolean accepted = scheduler.executeForPlayer(playerId, () -> {
            refreshing.remove(menu);
            if (menus.get(playerId) == menu) {
                action.accept(menu);
            }
        });
        if (!accepted) {
            refreshing.remove(menu);
        }
    }

    public void refreshAfter(UUID playerId, M menu, Duration delay, Consumer<M> action) {
        if (menus.get(playerId) != menu || !delayedRefreshes.add(menu)) {
            return;
        }
        try {
            scheduler.scheduleAsync(delay, () -> {
                delayedRefreshes.remove(menu);
                refresh(playerId, menu, action);
            });
        } catch (RuntimeException exception) {
            delayedRefreshes.remove(menu);
            throw exception;
        }
    }

    public Optional<M> current(UUID playerId) {
        return Optional.ofNullable(menus.get(playerId));
    }

    public void close(UUID playerId, M menu) {
        menus.computeIfPresent(playerId, (ignored, current) -> current == menu ? null : current);
        refreshing.remove(menu);
        delayedRefreshes.remove(menu);
    }
}
