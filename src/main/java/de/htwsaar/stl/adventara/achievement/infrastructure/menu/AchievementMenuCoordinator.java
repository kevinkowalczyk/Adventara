package de.htwsaar.stl.adventara.achievement.infrastructure.menu;

import de.htwsaar.stl.adventara.PlatformTaskScheduler;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.*;

/** Coordinates menu identity without depending on Minecraft or Inventory types. */
public final class AchievementMenuCoordinator<M> {
    private final PlatformTaskScheduler scheduler;
    private final Map<UUID, M> menus = new ConcurrentHashMap<>();
    private final Set<M> refreshing = Collections.synchronizedSet(Collections.newSetFromMap(new IdentityHashMap<>()));

    public AchievementMenuCoordinator(PlatformTaskScheduler scheduler) { this.scheduler = scheduler; }

    public void open(UUID player, Supplier<M> create, Consumer<M> present) {
        scheduler.executeForPlayer(player, () -> {
            M menu = create.get();
            if (menu == null) return;
            menus.put(player, menu);
            present.accept(menu);
        });
    }

    public void act(UUID player, M menu, Consumer<M> action) {
        scheduler.executeForPlayer(player, () -> {
            if (menus.get(player) == menu) action.accept(menu);
        });
    }

    public void refresh(UUID player, M menu, Consumer<M> action) {
        if (!refreshing.add(menu)) return;
        boolean accepted = scheduler.executeForPlayer(player, () -> {
            refreshing.remove(menu);
            if (menus.get(player) == menu) action.accept(menu);
        });
        if (!accepted) refreshing.remove(menu);
    }

    public Optional<M> current(UUID player) { return Optional.ofNullable(menus.get(player)); }
    public void close(UUID player, M menu) {
        menus.computeIfPresent(player, (ignored, current) -> current == menu ? null : current);
        refreshing.remove(menu);
    }
}
