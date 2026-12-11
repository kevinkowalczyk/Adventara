package io.github.kevinkowalczyk.adventara.skills.bukkit.actionbar;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.bukkit.actionbar.ActionbarArbiter;
import io.github.kevinkowalczyk.adventara.bukkit.actionbar.ActionbarBlocker;
import io.github.kevinkowalczyk.adventara.bukkit.actionbar.ActionbarPriority;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;

class ActionbarTrackerMockBukkitTest extends MockBukkitTestBase {

    @Nested
    class Countdown {

        @Test
        void usesVirtualTicks() {
            // Arrange
            DefaultListableBeanFactory blockerBeans = new DefaultListableBeanFactory();
            ActionbarArbiter arbiter = new ActionbarArbiter(
                    blockerBeans.getBeanProvider(ActionbarBlocker.class));
            ActionbarTracker tracker = new ActionbarTracker(plugin, arbiter);
            var player = addSchedulingPlayer();

            // Act
            tracker.displayActionbar(player.getUniqueId(), AbilityType.SUPER_BREAKER, 2);
            server.getScheduler().performTicks(1);

            // Assert
            assertThat(plainActionbar(player.nextActionBar())).contains("Super Breaker • 2s");

            // Act
            server.getScheduler().performTicks(20);

            // Assert
            assertThat(plainActionbar(player.nextActionBar())).contains("Super Breaker • 1s");
        }

        @Test
        void expiresAndClearsItsActionbar() {
            // Arrange
            var player = addSchedulingPlayer();
            ActionbarTracker tracker = new ActionbarTracker(plugin,
                    new ActionbarArbiter(new DefaultListableBeanFactory()
                            .getBeanProvider(ActionbarBlocker.class)));

            // Act
            tracker.displayActionbar(player.getUniqueId(), AbilityType.SUPER_BREAKER, 2);
            server.getScheduler().performTicks(1);

            // Assert
            assertThat(plainActionbar(player.nextActionBar())).contains("Super Breaker • 2s");

            // Act
            server.getScheduler().performTicks(20);

            // Assert
            assertThat(plainActionbar(player.nextActionBar())).contains("Super Breaker • 1s");

            // Act
            server.getScheduler().performTicks(20);

            // Assert
            assertThat(plainActionbar(player.nextActionBar())).isEmpty();
        }

        @Test
        void stopsAfterThePlayerGoesOffline() {
            // Arrange
            var player = addSchedulingPlayer();
            ActionbarTracker tracker = new ActionbarTracker(plugin,
                    new ActionbarArbiter(new DefaultListableBeanFactory()
                            .getBeanProvider(ActionbarBlocker.class)));

            // Act
            tracker.displayActionbar(player.getUniqueId(), AbilityType.SUPER_BREAKER, 2);
            server.getScheduler().performTicks(1);

            // Assert
            assertThat(plainActionbar(player.nextActionBar())).contains("Super Breaker • 2s");

            // Act
            boolean disconnected = player.disconnect();
            server.getScheduler().performTicks(20);

            // Assert
            assertThat(disconnected).isTrue();
            assertThat(player.nextActionBar()).isNull();
        }
    }

    @Nested
    class Arbitration {

        @Test
        void yieldsWhenTheArbiterBlockerHoldsAbilityPriority() {
            // Arrange
            var player = addSchedulingPlayer();
            ActionbarBlocker blocker = (playerId, priority) -> priority == ActionbarPriority.ABILITY;
            DefaultListableBeanFactory blockerBeans = new DefaultListableBeanFactory();
            blockerBeans.registerSingleton("conversationBlocker", blocker);
            ActionbarTracker tracker = new ActionbarTracker(plugin,
                    new ActionbarArbiter(blockerBeans.getBeanProvider(ActionbarBlocker.class)));

            // Act
            tracker.displayActionbar(player.getUniqueId(), AbilityType.SUPER_BREAKER, 2);
            server.getScheduler().performTicks(1);

            // Assert
            assertThat(player.nextActionBar()).isNull();
        }
    }

    @Nested
    class Display {

        @Test
        void ignoresAnAlreadyOfflinePlayer() {
            // Arrange
            var player = addSchedulingPlayer();
            assertThat(player.disconnect()).isTrue();
            ActionbarTracker tracker = new ActionbarTracker(plugin,
                    new ActionbarArbiter(new DefaultListableBeanFactory()
                            .getBeanProvider(ActionbarBlocker.class)));

            // Act
            tracker.displayActionbar(player.getUniqueId(), AbilityType.SUPER_BREAKER, 2);

            // Assert
            assertThat(player.nextActionBar()).isNull();
        }
    }

    private static String plainActionbar(net.kyori.adventure.text.Component message) {
        return message == null ? null : net.kyori.adventure.text.serializer.plain
                .PlainTextComponentSerializer.plainText().serialize(message);
    }
}
