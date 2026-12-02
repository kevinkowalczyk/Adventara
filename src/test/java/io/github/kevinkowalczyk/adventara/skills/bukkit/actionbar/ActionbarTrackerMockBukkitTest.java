package io.github.kevinkowalczyk.adventara.skills.bukkit.actionbar;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.bukkit.actionbar.ActionbarArbiter;
import io.github.kevinkowalczyk.adventara.bukkit.actionbar.ActionbarBlocker;
import io.github.kevinkowalczyk.adventara.bukkit.actionbar.ActionbarPriority;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;

class ActionbarTrackerMockBukkitTest extends MockBukkitTestBase {

    @Test
    void actionbarCountdownUsesVirtualTicks() {
        DefaultListableBeanFactory blockerBeans = new DefaultListableBeanFactory();
        ActionbarArbiter arbiter = new ActionbarArbiter(
                blockerBeans.getBeanProvider(ActionbarBlocker.class));
        ActionbarTracker tracker = new ActionbarTracker(plugin, arbiter);
        var player = addSchedulingPlayer();

        tracker.displayActionbar(player.getUniqueId(), AbilityType.SUPER_BREAKER, 2);
        server.getScheduler().performTicks(1);
        assertThat(plainActionbar(player.nextActionBar())).contains("Super Breaker • 2s");
        server.getScheduler().performTicks(20);
        assertThat(plainActionbar(player.nextActionBar())).contains("Super Breaker • 1s");
    }

    @Test
    void actionbarTrackerYieldsWhenTheArbiterBlockerHoldsAbilityPriority() {
        var player = addSchedulingPlayer();
        ActionbarBlocker blocker = (playerId, priority) -> priority == ActionbarPriority.ABILITY;
        DefaultListableBeanFactory blockerBeans = new DefaultListableBeanFactory();
        blockerBeans.registerSingleton("conversationBlocker", blocker);
        ActionbarTracker tracker = new ActionbarTracker(plugin,
                new ActionbarArbiter(blockerBeans.getBeanProvider(ActionbarBlocker.class)));

        tracker.displayActionbar(player.getUniqueId(), AbilityType.SUPER_BREAKER, 2);
        server.getScheduler().performTicks(1);

        assertThat(player.nextActionBar()).isNull();
    }

    @Test
    void actionbarForAnAlreadyOfflinePlayerIsIgnored() {
        var player = addSchedulingPlayer();
        assertThat(player.disconnect()).isTrue();
        ActionbarTracker tracker = new ActionbarTracker(plugin,
                new ActionbarArbiter(new DefaultListableBeanFactory()
                        .getBeanProvider(ActionbarBlocker.class)));

        tracker.displayActionbar(player.getUniqueId(), AbilityType.SUPER_BREAKER, 2);

        assertThat(player.nextActionBar()).isNull();
    }

    @Test
    void countdownExpiresAndClearsItsActionbar() {
        var player = addSchedulingPlayer();
        ActionbarTracker tracker = new ActionbarTracker(plugin,
                new ActionbarArbiter(new DefaultListableBeanFactory()
                        .getBeanProvider(ActionbarBlocker.class)));

        tracker.displayActionbar(player.getUniqueId(), AbilityType.SUPER_BREAKER, 2);
        server.getScheduler().performTicks(1);
        assertThat(plainActionbar(player.nextActionBar())).contains("Super Breaker • 2s");
        server.getScheduler().performTicks(20);
        assertThat(plainActionbar(player.nextActionBar())).contains("Super Breaker • 1s");
        server.getScheduler().performTicks(20);

        assertThat(plainActionbar(player.nextActionBar())).isEmpty();
    }

    @Test
    void countdownStopsAfterPlayerGoesOffline() {
        var player = addSchedulingPlayer();
        ActionbarTracker tracker = new ActionbarTracker(plugin,
                new ActionbarArbiter(new DefaultListableBeanFactory()
                        .getBeanProvider(ActionbarBlocker.class)));

        tracker.displayActionbar(player.getUniqueId(), AbilityType.SUPER_BREAKER, 2);
        server.getScheduler().performTicks(1);
        assertThat(plainActionbar(player.nextActionBar())).contains("Super Breaker • 2s");
        assertThat(player.disconnect()).isTrue();
        server.getScheduler().performTicks(20);

        assertThat(player.nextActionBar()).isNull();
    }

    private static String plainActionbar(net.kyori.adventure.text.Component message) {
        return message == null ? null : net.kyori.adventure.text.serializer.plain
                .PlainTextComponentSerializer.plainText().serialize(message);
    }
}
