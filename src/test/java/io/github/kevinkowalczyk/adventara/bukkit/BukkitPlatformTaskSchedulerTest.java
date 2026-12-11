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
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class BukkitPlatformTaskSchedulerTest extends MockBukkitTestBase {

    private BukkitPlatformTaskScheduler scheduler;

    @BeforeEach
    void setUp() {
        scheduler = new BukkitPlatformTaskScheduler(plugin);
    }

    @Nested
    class ExecuteForPlayer {

        @Test
        void runsOnThePlayerSchedulerAndRejectsOfflinePlayers() {
            // Arrange
            PlayerMock player = server.addPlayer();
            AtomicInteger executions = new AtomicInteger();

            // Act
            boolean scheduled = scheduler.executeForPlayer(player.getUniqueId(), executions::incrementAndGet);

            // Assert
            assertThat(scheduled).isTrue();
            assertThat(executions).hasValue(0);

            // Act
            server.getScheduler().performTicks(1);

            // Assert
            assertThat(executions).hasValue(1);

            // Act
            player.disconnect();
            boolean scheduledOffline = scheduler.executeForPlayer(player.getUniqueId(), executions::incrementAndGet);

            // Assert
            assertThat(scheduledOffline).isFalse();
            assertThat(executions).hasValue(1);
        }
    }

    @Nested
    class ExecuteGlobal {

        @Test
        void runsAfterTheServerAdvancesATick() {
            // Arrange
            AtomicInteger executions = new AtomicInteger();

            // Act
            scheduler.executeGlobal(executions::incrementAndGet);

            // Assert
            assertThat(executions).hasValue(0);

            // Act
            server.getScheduler().performTicks(1);

            // Assert
            assertThat(executions).hasValue(1);
        }
    }

    @Nested
    class ExecuteAt {

        @Test
        void runsAfterATickAndRejectsAnUnknownWorld() {
            // Arrange
            PlayerMock player = server.addPlayer();
            World world = player.getWorld();
            AtomicInteger executions = new AtomicInteger();

            // Act
            boolean known = scheduler.executeAt(world.getUID(), -17, 33, executions::incrementAndGet);
            boolean unknown = scheduler.executeAt(UUID.randomUUID(), 0, 0, executions::incrementAndGet);

            // Assert
            assertThat(known).isTrue();
            assertThat(unknown).isFalse();
            assertThat(executions).hasValue(0);

            // Act
            server.getScheduler().performTicks(1);

            // Assert
            assertThat(executions).hasValue(1);
        }
    }

    @Nested
    class Async {

        @Test
        void honorsItsTickConvertedDelay() throws InterruptedException {
            // Arrange
            CountDownLatch completed = new CountDownLatch(1);

            // Act
            scheduler.scheduleAsync(Duration.ofMillis(100), completed::countDown);
            server.getScheduler().performTicks(1);

            // Assert
            assertThat(completed.getCount()).isEqualTo(1);

            // Act
            server.getScheduler().performTicks(1);

            // Assert
            assertThat(completed.await(1, TimeUnit.SECONDS)).isTrue();
        }

        @Test
        void runsAfterItsInitialDelayAndOnTheNextPeriod() throws InterruptedException {
            // Arrange
            CountDownLatch executions = new CountDownLatch(2);

            // Act
            scheduler.scheduleAsyncAtFixedRate(
                    Duration.ofMillis(50), Duration.ofMillis(50), executions::countDown);
            server.getScheduler().performTicks(2);

            // Assert
            assertThat(executions.await(1, TimeUnit.SECONDS)).isTrue();
        }
    }
}
