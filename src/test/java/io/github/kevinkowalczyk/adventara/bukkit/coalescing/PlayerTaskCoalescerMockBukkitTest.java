package io.github.kevinkowalczyk.adventara.bukkit.coalescing;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class PlayerTaskCoalescerMockBukkitTest extends MockBukkitTestBase {

    private PlayerTaskCoalescer coalescer;

    @BeforeEach
    void setUp() {
        coalescer = new PlayerTaskCoalescer(plugin);
    }

    @Nested
    class ScheduleNextTick {

        @Test
        void coalescesTasksByPlayerAndChannel() {
            // Arrange
            PlayerMock player = server.addPlayer();
            AtomicInteger firstChannel = new AtomicInteger();
            AtomicInteger coalesced = new AtomicInteger();
            AtomicInteger secondChannel = new AtomicInteger();
            coalescer.scheduleNextTick(
                    player, PlayerTaskCoalescer.Channel.BOSS_BAR, firstChannel::incrementAndGet);
            coalescer.scheduleNextTick(
                    player, PlayerTaskCoalescer.Channel.BOSS_BAR, coalesced::incrementAndGet);
            coalescer.scheduleNextTick(
                    player, PlayerTaskCoalescer.Channel.QUEST_SCOREBOARD,
                    secondChannel::incrementAndGet);

            // Act
            server.getScheduler().performTicks(1);

            // Assert
            assertThat(firstChannel).hasValue(0);
            assertThat(coalesced).hasValue(0);
            assertThat(secondChannel).hasValue(0);

            // Act
            server.getScheduler().performTicks(1);

            // Assert
            assertThat(firstChannel).hasValue(1);
            assertThat(coalesced).hasValue(0);
            assertThat(secondChannel).hasValue(1);
        }
    }

    @Nested
    class Cancel {

        @Test
        void suppressesTheRetiredTaskAndAllowsReplacementWork() {
            // Arrange
            PlayerMock player = server.addPlayer();
            AtomicInteger cancelledTask = new AtomicInteger();
            AtomicInteger replacementTask = new AtomicInteger();
            PlayerTaskCoalescer.Channel channel = PlayerTaskCoalescer.Channel.BOSS_BAR;
            coalescer.scheduleNextTick(player, channel, cancelledTask::incrementAndGet);
            coalescer.cancel(player.getUniqueId(), channel);
            coalescer.scheduleNextTick(player, channel, replacementTask::incrementAndGet);

            // Act
            server.getScheduler().performTicks(2);

            // Assert
            assertThat(cancelledTask).hasValue(0);
            assertThat(replacementTask).hasValue(1);
        }
    }

    @Nested
    class Relog {

        @Test
        void retiresWorkBoundToThePreviousPlayerObject() {
            // Arrange
            PlayerMock original = server.addPlayer();
            UUID playerId = original.getUniqueId();
            AtomicInteger retiredTask = new AtomicInteger();
            AtomicInteger replacementTask = new AtomicInteger();
            PlayerTaskCoalescer.Channel channel = PlayerTaskCoalescer.Channel.QUEST_SCOREBOARD;
            coalescer.scheduleNextTick(original, channel, retiredTask::incrementAndGet);
            assertThat(original.disconnect()).isTrue();

            // disconnect() removes it from the online player lookup but leaves PlayerMock valid.
            PlayerMock reconnected = new PlayerMock(server, original.getName(), playerId);
            server.addPlayer(reconnected);
            coalescer.scheduleNextTick(reconnected, channel, replacementTask::incrementAndGet);

            // Act
            server.getScheduler().performTicks(2);

            // Assert
            assertThat(retiredTask).hasValue(0);
            assertThat(replacementTask).hasValue(0);

            // Act
            coalescer.scheduleNextTick(reconnected, channel, replacementTask::incrementAndGet);
            server.getScheduler().performTicks(2);

            // Assert
            assertThat(retiredTask).hasValue(0);
            assertThat(replacementTask).hasValue(1);
        }
    }
}
