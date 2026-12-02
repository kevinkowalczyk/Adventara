package io.github.kevinkowalczyk.adventara.bukkit;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.bukkit.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class BukkitPlatformTaskSchedulerTest extends MockBukkitTestBase {

    private BukkitPlatformTaskScheduler scheduler;

    @BeforeEach
    void setUp() {
        scheduler = new BukkitPlatformTaskScheduler(plugin);
    }

    @Test
    void executeForPlayer_ShouldRunOnThePlayerSchedulerAndRejectOfflinePlayers() {
        PlayerMock player = server.addPlayer();
        AtomicInteger executions = new AtomicInteger();

        assertThat(scheduler.executeForPlayer(player.getUniqueId(), executions::incrementAndGet))
                .isTrue();
        assertThat(executions).hasValue(0);

        server.getScheduler().performTicks(1);

        assertThat(executions).hasValue(1);

        player.disconnect();
        assertThat(scheduler.executeForPlayer(player.getUniqueId(), executions::incrementAndGet))
                .isFalse();
        assertThat(executions).hasValue(1);
    }

    @Test
    void executeGlobal_ShouldRunAfterTheServerAdvancesATick() {
        AtomicInteger executions = new AtomicInteger();

        scheduler.executeGlobal(executions::incrementAndGet);

        assertThat(executions).hasValue(0);
        server.getScheduler().performTicks(1);
        assertThat(executions).hasValue(1);
    }

    @Test
    void executeAt_ShouldRunAfterATickAndRejectAnUnknownWorld() {
        PlayerMock player = server.addPlayer();
        World world = player.getWorld();
        AtomicInteger executions = new AtomicInteger();

        assertThat(scheduler.executeAt(world.getUID(), -17, 33, executions::incrementAndGet))
                .isTrue();
        assertThat(scheduler.executeAt(UUID.randomUUID(), 0, 0, executions::incrementAndGet))
                .isFalse();
        assertThat(executions).hasValue(0);

        server.getScheduler().performTicks(1);

        assertThat(executions).hasValue(1);
    }

    @Test
    void scheduleAsync_ShouldHonorItsTickConvertedDelay() throws InterruptedException {
        CountDownLatch completed = new CountDownLatch(1);

        scheduler.scheduleAsync(Duration.ofMillis(100), completed::countDown);

        server.getScheduler().performTicks(1);
        assertThat(completed.getCount()).isEqualTo(1);

        server.getScheduler().performTicks(1);
        assertThat(completed.await(1, TimeUnit.SECONDS)).isTrue();
    }

    @Test
    void scheduleAsyncAtFixedRate_ShouldRunAfterItsInitialDelayAndOnTheNextPeriod()
            throws InterruptedException {
        CountDownLatch executions = new CountDownLatch(2);

        scheduler.scheduleAsyncAtFixedRate(
                Duration.ofMillis(50), Duration.ofMillis(50), executions::countDown);

        server.getScheduler().performTicks(2);

        assertThat(executions.await(1, TimeUnit.SECONDS)).isTrue();
    }
}
