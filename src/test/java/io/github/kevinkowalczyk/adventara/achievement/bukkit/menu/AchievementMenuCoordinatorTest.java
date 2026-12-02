package io.github.kevinkowalczyk.adventara.achievement.bukkit.menu;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.TaskHandle;
import io.github.kevinkowalczyk.adventara.testsupport.TestPlatformTaskScheduler;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class AchievementMenuCoordinatorTest {
    private final Queue<Runnable> tasks = new ArrayDeque<>();
    private final List<Object> presentedMenus = new ArrayList<>();
    private final AtomicInteger delayedSubmissions = new AtomicInteger();
    private final TestPlatformTaskScheduler scheduler = new TestPlatformTaskScheduler() {
        @Override
        public TaskHandle scheduleAsync(Duration delay, Runnable action) {
            delayedSubmissions.incrementAndGet();
            return super.scheduleAsync(delay, action);
        }

        @Override
        public boolean executeForPlayer(UUID player, Runnable action) {
            tasks.add(action);
            return true;
        }
    };
    private final AchievementMenuCoordinator<Object> menus =
            new AchievementMenuCoordinator<>(scheduler);

    @Test
    void open_ShouldConstructAndPresentIndependentMenusOnlyInPlayerContext() {
        UUID firstPlayer = UUID.randomUUID();
        UUID secondPlayer = UUID.randomUUID();
        AtomicInteger creations = new AtomicInteger();
        var presented = new ArrayList<>();
        menus.open(firstPlayer, () -> {
            creations.incrementAndGet();
            return new Object();
        }, presented::add);
        menus.open(secondPlayer, () -> {
            creations.incrementAndGet();
            return new Object();
        }, presented::add);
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
        UUID player = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        Object first = new Object();
        Object replacement = new Object();
        AtomicInteger clicks = new AtomicInteger();
        menus.open(player, () -> first, presentedMenus::add);
        tasks.remove().run();
        menus.act(player, first, ignored -> clicks.incrementAndGet());
        menus.open(player, () -> replacement, presentedMenus::add);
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
        menus.open(player, () -> menu, presentedMenus::add);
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
    void refreshAfter_ShouldSubmitOnlyOneDelayedRefreshPerHolder() {
        UUID player = UUID.randomUUID();
        Object menu = new Object();
        AtomicInteger renders = new AtomicInteger();
        menus.open(player, () -> menu, presentedMenus::add);
        tasks.remove().run();

        menus.refreshAfter(player, menu, Duration.ofMillis(250),
                ignored -> renders.incrementAndGet());
        menus.refreshAfter(player, menu, Duration.ofMillis(250),
                ignored -> renders.incrementAndGet());
        assertThat(delayedSubmissions.get()).isEqualTo(1);
        scheduler.advanceTimeBy(Duration.ofMillis(250));
        assertThat(tasks).hasSize(1);
        tasks.remove().run();
        assertThat(renders.get()).isEqualTo(1);
        menus.refreshAfter(player, menu, Duration.ofMillis(250),
                ignored -> renders.incrementAndGet());
        menus.close(player, menu);
        scheduler.advanceTimeBy(Duration.ofMillis(250));
        assertThat(tasks).isEmpty();
        assertThat(renders.get()).isEqualTo(1);
    }

    @Test
    void close_ShouldCompareHolderIdentityEvenWhenContentsAreEqual() {
        UUID player = UUID.randomUUID();
        Object oldMenu = new String("equal contents");
        Object replacement = new String("equal contents");
        menus.open(player, () -> oldMenu, presentedMenus::add);
        tasks.remove().run();
        menus.open(player, () -> replacement, presentedMenus::add);
        tasks.remove().run();

        menus.close(player, oldMenu);

        assertThat(menus.current(player)).containsSame(replacement);
    }
}
