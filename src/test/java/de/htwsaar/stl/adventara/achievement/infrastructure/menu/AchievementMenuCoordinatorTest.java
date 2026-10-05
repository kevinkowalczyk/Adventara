package de.htwsaar.stl.adventara.achievement.infrastructure.menu;

import de.htwsaar.stl.adventara.TestPlatformTaskScheduler;
import org.junit.jupiter.api.Test;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.assertj.core.api.Assertions.assertThat;

class AchievementMenuCoordinatorTest {
    private final Queue<Runnable> tasks = new ArrayDeque<>();
    private final TestPlatformTaskScheduler scheduler = new TestPlatformTaskScheduler() {
        @Override public boolean executeForPlayer(UUID player, Runnable action) { tasks.add(action); return true; }
    };
    private final AchievementMenuCoordinator<Object> menus = new AchievementMenuCoordinator<>(scheduler);

    @Test
    void open_ShouldConstructAndPresentIndependentMenusOnlyInPlayerContext() {
        UUID firstPlayer = UUID.randomUUID(), secondPlayer = UUID.randomUUID();
        AtomicInteger creations = new AtomicInteger();
        var presented = new ArrayList<>();
        menus.open(firstPlayer, () -> { creations.incrementAndGet(); return new Object(); }, presented::add);
        menus.open(secondPlayer, () -> { creations.incrementAndGet(); return new Object(); }, presented::add);
        assertThat(creations.get()).isZero();
        tasks.remove().run();
        tasks.remove().run();
        assertThat(presented).hasSize(2);
        assertThat(presented.getFirst()).isNotSameAs(presented.getLast());
        assertThat(menus.current(firstPlayer)).contains(presented.getFirst());
        assertThat(menus.current(secondPlayer)).contains(presented.getLast());
    }

    @Test
    void closeAndActions_ShouldIgnoreAnOlderOrForeignHolder() {
        UUID player = UUID.randomUUID(), other = UUID.randomUUID();
        Object first = new Object(), replacement = new Object();
        AtomicInteger clicks = new AtomicInteger();
        menus.open(player, () -> first, ignored -> {});
        tasks.remove().run();
        menus.act(player, first, ignored -> clicks.incrementAndGet());
        menus.open(player, () -> replacement, ignored -> {});
        tasks.remove().run();
        tasks.remove().run();
        menus.close(player, first);
        menus.act(other, replacement, ignored -> clicks.incrementAndGet());
        tasks.remove().run();

        assertThat(menus.current(player)).contains(replacement);
        assertThat(clicks.get()).isEqualTo(1);
        menus.act(player, first, ignored -> clicks.incrementAndGet());
        tasks.remove().run();
        assertThat(clicks.get()).isEqualTo(1);
    }
    @Test
    void refresh_ShouldCoalesceAndIgnoreAClosedHolder() {
        UUID player = UUID.randomUUID();
        Object menu = new Object();
        AtomicInteger renders = new AtomicInteger();
        menus.open(player, () -> menu, ignored -> {});
        tasks.remove().run();
        menus.refresh(player, menu, ignored -> renders.incrementAndGet());
        menus.refresh(player, menu, ignored -> renders.incrementAndGet());
        assertThat(tasks).hasSize(1);
        tasks.remove().run();
        assertThat(renders.get()).isEqualTo(1);
        menus.refresh(player, menu, ignored -> renders.incrementAndGet());
        menus.close(player, menu);
        tasks.remove().run();
        assertThat(renders.get()).isEqualTo(1);
    }
    @Test
    void close_ShouldCompareHolderIdentityEvenWhenContentsAreEqual() {
        UUID player = UUID.randomUUID();
        Object oldMenu = new String("equal contents");
        Object replacement = new String("equal contents");
        menus.open(player, () -> oldMenu, ignored -> {});
        tasks.remove().run();
        menus.open(player, () -> replacement, ignored -> {});
        tasks.remove().run();

        menus.close(player, oldMenu);

        assertThat(menus.current(player)).containsSame(replacement);
    }
}
