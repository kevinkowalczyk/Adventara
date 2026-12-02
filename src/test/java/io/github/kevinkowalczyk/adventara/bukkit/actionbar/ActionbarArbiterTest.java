package io.github.kevinkowalczyk.adventara.bukkit.actionbar;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;

class ActionbarArbiterTest {

    @Test
    void higherPrioritiesReplaceLowerPrioritiesWithinTheSameWindow() {
        AtomicLong clock = new AtomicLong(1L);
        ActionbarArbiter arbiter = new ActionbarArbiter(clock::get, blockers());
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
        ActionbarArbiter arbiter = new ActionbarArbiter(clock::get, blockers());
        UUID player = UUID.randomUUID();

        assertThat(arbiter.tryDisplay(player, ActionbarPriority.ABILITY)).isTrue();
        clock.addAndGet(1_000_000_000L);

        assertThat(arbiter.tryDisplay(player, ActionbarPriority.WAYFINDER)).isTrue();
    }

    @Test
    void samePriorityCanRefreshAndPlayerStateCanBeForgotten() {
        AtomicLong clock = new AtomicLong(1L);
        ActionbarArbiter arbiter = new ActionbarArbiter(clock::get, blockers());
        UUID player = UUID.randomUUID();

        assertThat(arbiter.tryDisplay(player, ActionbarPriority.DIALOG)).isTrue();
        assertThat(arbiter.tryDisplay(player, ActionbarPriority.DIALOG)).isTrue();
        assertThat(arbiter.tryDisplay(player, ActionbarPriority.WAYFINDER)).isFalse();

        arbiter.forget(player);

        assertThat(arbiter.tryDisplay(player, ActionbarPriority.WAYFINDER)).isTrue();
    }

    @Test
    void menuFeedbackStaysReadableForThreeSecondsBeforeTheWayfinderReturns() {
        AtomicLong clock = new AtomicLong(1L);
        ActionbarArbiter arbiter = new ActionbarArbiter(clock::get, blockers());
        UUID player = UUID.randomUUID();

        assertThat(arbiter.tryDisplay(player, ActionbarPriority.WAYFINDER)).isTrue();
        assertThat(arbiter.tryDisplay(player, ActionbarPriority.FEEDBACK)).isTrue();
        clock.addAndGet(2_000_000_000L);
        assertThat(arbiter.tryDisplay(player, ActionbarPriority.WAYFINDER)).isFalse();
        assertThat(arbiter.tryDisplay(player, ActionbarPriority.DIALOG)).isTrue();

        clock.addAndGet(1_000_000_000L);
        assertThat(arbiter.tryDisplay(player, ActionbarPriority.FEEDBACK)).isTrue();
        clock.addAndGet(3_000_000_000L);
        assertThat(arbiter.tryDisplay(player, ActionbarPriority.WAYFINDER)).isTrue();
    }

    @Test
    void abilityCountdownPausesOnlyOneSecondForMenuFeedback() {
        AtomicLong clock = new AtomicLong(1L);
        ActionbarArbiter arbiter = new ActionbarArbiter(clock::get, blockers());
        UUID player = UUID.randomUUID();

        assertThat(arbiter.tryDisplay(player, ActionbarPriority.ABILITY)).isTrue();
        assertThat(arbiter.tryDisplay(player, ActionbarPriority.FEEDBACK)).isTrue();
        clock.addAndGet(500_000_000L);
        assertThat(arbiter.tryDisplay(player, ActionbarPriority.ABILITY)).isFalse();
        clock.addAndGet(500_000_000L);
        assertThat(arbiter.tryDisplay(player, ActionbarPriority.ABILITY)).isTrue();
        assertThat(arbiter.tryDisplay(player, ActionbarPriority.WAYFINDER)).isFalse();
    }

    @Test
    void blockersCanHoldTheActionBarForLowerPriorities() {
        UUID talking = UUID.randomUUID();
        ActionbarBlocker conversation = (playerId, priority) ->
                playerId.equals(talking) && priority != ActionbarPriority.DIALOG;
        ActionbarArbiter arbiter = new ActionbarArbiter(new AtomicLong(1L)::get, blockers(conversation));

        assertThat(arbiter.tryDisplay(talking, ActionbarPriority.WAYFINDER)).isFalse();
        assertThat(arbiter.tryDisplay(talking, ActionbarPriority.ABILITY)).isFalse();
        assertThat(arbiter.tryDisplay(talking, ActionbarPriority.DIALOG)).isTrue();
        assertThat(arbiter.tryDisplay(UUID.randomUUID(), ActionbarPriority.WAYFINDER)).isTrue();
    }

    private static ObjectProvider<ActionbarBlocker> blockers(ActionbarBlocker... blockers) {
        DefaultListableBeanFactory beans = new DefaultListableBeanFactory();
        for (int index = 0; index < blockers.length; index++) {
            beans.registerSingleton("blocker" + index, blockers[index]);
        }
        return beans.getBeanProvider(ActionbarBlocker.class);
    }
}
