package de.htwsaar.stl.adventara.bukkit.gui;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class ActionbarArbiterTest {

    @Test
    void higherPrioritiesReplaceLowerPrioritiesWithinTheSameWindow() {
        AtomicLong clock = new AtomicLong(1L);
        ActionbarArbiter arbiter = new ActionbarArbiter(clock::get);
        UUID player = UUID.randomUUID();

        assertThat(arbiter.tryDisplay(player, ActionbarPriority.WAYFINDER)).isTrue();
        assertThat(arbiter.tryDisplay(player, ActionbarPriority.ABILITY)).isTrue();
        assertThat(arbiter.tryDisplay(player, ActionbarPriority.WAYFINDER)).isFalse();
        assertThat(arbiter.tryDisplay(player, ActionbarPriority.DIALOG)).isTrue();
        assertThat(arbiter.tryDisplay(player, ActionbarPriority.ABILITY)).isFalse();
    }

    @Test
    void lowerPrioritiesCanDisplayAfterTheWindowExpires() {
        AtomicLong clock = new AtomicLong(1L);
        ActionbarArbiter arbiter = new ActionbarArbiter(clock::get);
        UUID player = UUID.randomUUID();

        assertThat(arbiter.tryDisplay(player, ActionbarPriority.ABILITY)).isTrue();
        clock.addAndGet(1_000_000_000L);

        assertThat(arbiter.tryDisplay(player, ActionbarPriority.WAYFINDER)).isTrue();
    }

    @Test
    void samePriorityCanRefreshAndPlayerStateCanBeForgotten() {
        AtomicLong clock = new AtomicLong(1L);
        ActionbarArbiter arbiter = new ActionbarArbiter(clock::get);
        UUID player = UUID.randomUUID();

        assertThat(arbiter.tryDisplay(player, ActionbarPriority.DIALOG)).isTrue();
        assertThat(arbiter.tryDisplay(player, ActionbarPriority.DIALOG)).isTrue();
        assertThat(arbiter.tryDisplay(player, ActionbarPriority.WAYFINDER)).isFalse();

        arbiter.forget(player);

        assertThat(arbiter.tryDisplay(player, ActionbarPriority.WAYFINDER)).isTrue();
    }
}
