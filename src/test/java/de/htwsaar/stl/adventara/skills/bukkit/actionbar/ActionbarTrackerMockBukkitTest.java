package de.htwsaar.stl.adventara.skills.bukkit.actionbar;

import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.bukkit.actionbar.ActionbarArbiter;
import de.htwsaar.stl.adventara.bukkit.actionbar.ActionbarBlocker;
import de.htwsaar.stl.adventara.bukkit.actionbar.ActionbarPriority;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;

class ActionbarTrackerMockBukkitTest extends MockBukkitTestBase {

    @Test
    void actionbarCountdownUsesVirtualTicks() {
        DefaultListableBeanFactory blockerBeans = new DefaultListableBeanFactory();
        ActionbarArbiter arbiter = new ActionbarArbiter(
                blockerBeans.getBeanProvider(ActionbarBlocker.class));
        ActionbarTracker tracker = new ActionbarTracker(plugin, arbiter);
        var player = server.addPlayer("AbilityUser");

        tracker.displayActionbar(player.getUniqueId(), AbilityType.SUPER_BREAKER, 2);
        server.getScheduler().performTicks(1);
        assertThat(plainActionbar(player.nextActionBar())).contains("Super Breaker • 2s");
        server.getScheduler().performTicks(20);
        assertThat(plainActionbar(player.nextActionBar())).contains("Super Breaker • 1s");
    }

    @Test
    void actionbarTrackerYieldsWhenTheArbiterBlockerHoldsAbilityPriority() {
        var player = server.addPlayer("ConversationPlayer");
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
        var player = server.addPlayer("OfflineAbilityUser");
        assertThat(player.disconnect()).isTrue();
        ActionbarTracker tracker = new ActionbarTracker(plugin,
                new ActionbarArbiter(new DefaultListableBeanFactory()
                        .getBeanProvider(ActionbarBlocker.class)));

        tracker.displayActionbar(player.getUniqueId(), AbilityType.SUPER_BREAKER, 2);

        assertThat(player.nextActionBar()).isNull();
    }

    @Test
    @Disabled("MockBukkit: PaperScheduledTask.cancel() is not implemented.")
    void countdownExpiresAndClearsItsActionbar() {
        var player = server.addPlayer("ExpiringAbilityUser");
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
    @Disabled("MockBukkit: PaperScheduledTask.cancel() is not implemented.")
    void countdownStopsAfterPlayerGoesOffline() {
        var player = server.addPlayer("OfflineDuringCountdown");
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
