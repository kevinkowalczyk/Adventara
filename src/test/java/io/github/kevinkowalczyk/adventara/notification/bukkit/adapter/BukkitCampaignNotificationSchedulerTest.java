package io.github.kevinkowalczyk.adventara.notification.bukkit.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.TaskHandle;
import io.github.kevinkowalczyk.adventara.testsupport.TestPlatformTaskScheduler;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class BukkitCampaignNotificationSchedulerTest {

    private static final UUID PLAYER = UUID.fromString("34272542-9234-47e7-98cc-dd6050eb6612");
    private static final Duration DELAY = Duration.ofMillis(50);
    private final List<String> callbacks = new ArrayList<>();
    private final TestPlatformTaskScheduler scheduler = new TestPlatformTaskScheduler();
    private final BukkitCampaignNotificationScheduler adapter =
            new BukkitCampaignNotificationScheduler(scheduler);

    @Nested
    class Defer {

        @Test
        void runsOnlyAfterTheWindowInTheRecipientContext() {
            // Act
            adapter.defer(PLAYER, DELAY, () -> callbacks.add("ready"),
                    () -> callbacks.add("unavailable"));
            scheduler.advanceTimeBy(Duration.ofMillis(49));

            // Assert
            assertThat(callbacks).isEmpty();

            // Act
            scheduler.advanceTimeBy(Duration.ofMillis(1));

            // Assert
            assertThat(callbacks).containsExactly("ready");
        }

        @ParameterizedTest
        @ValueSource(booleans = {false, true})
        void reportsUnavailableOnceWhenDispatchIsRejectedOrFails(boolean fails) {
            // Arrange
            TestPlatformTaskScheduler rejectingScheduler = new TestPlatformTaskScheduler() {
                @Override
                public boolean executeForPlayer(UUID playerId, Runnable task) {
                    assertThat(playerId).isEqualTo(PLAYER);
                    if (fails) {
                        throw new IllegalStateException("scheduler unavailable");
                    }
                    return false;
                }
            };
            BukkitCampaignNotificationScheduler subject =
                    new BukkitCampaignNotificationScheduler(rejectingScheduler);

            // Act
            subject.defer(PLAYER, DELAY, () -> callbacks.add("ready"),
                    () -> callbacks.add("unavailable"));
            rejectingScheduler.advanceTimeBy(DELAY);

            // Assert
            assertThat(callbacks).containsExactly("unavailable");
        }
    }

    @Nested
    class Cancel {

        @Test
        void cancelledDelayDispatchesNeitherCallback() {
            // Arrange
            TaskHandle handle = adapter.defer(PLAYER, DELAY, () -> callbacks.add("ready"),
                    () -> callbacks.add("unavailable"));

            // Act
            handle.cancel();
            scheduler.advanceTimeBy(DELAY);

            // Assert
            assertThat(callbacks).isEmpty();
            assertThat(handle.isCancelled()).isTrue();
        }
    }
}
