package io.github.kevinkowalczyk.adventara.bukkit.actionbar;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;

class ActionbarArbiterTest {

    @Nested
    class Priority {

        @Test
        void higherPrioritiesReplaceLowerPrioritiesWithinTheSameWindow() {
            // Arrange
            AtomicLong clock = new AtomicLong(1L);
            ActionbarArbiter arbiter = new ActionbarArbiter(clock::get, blockers());
            UUID player = UUID.randomUUID();

            // Act
            boolean wayfinder = arbiter.tryDisplay(player, ActionbarPriority.WAYFINDER);
            boolean ability = arbiter.tryDisplay(player, ActionbarPriority.ABILITY);
            boolean lowerAgain = arbiter.tryDisplay(player, ActionbarPriority.WAYFINDER);
            boolean dialog = arbiter.tryDisplay(player, ActionbarPriority.DIALOG);
            boolean abilityAfterDialog = arbiter.tryDisplay(player, ActionbarPriority.ABILITY);

            // Assert
            assertThat(wayfinder).isTrue();
            assertThat(ability).isTrue();
            assertThat(lowerAgain).isFalse();
            assertThat(dialog).isTrue();
            assertThat(abilityAfterDialog).isFalse();
        }

        @Test
        void refreshesForTheSamePriorityAndForgetsPlayerState() {
            // Arrange
            AtomicLong clock = new AtomicLong(1L);
            ActionbarArbiter arbiter = new ActionbarArbiter(clock::get, blockers());
            UUID player = UUID.randomUUID();

            // Act
            boolean firstDialog = arbiter.tryDisplay(player, ActionbarPriority.DIALOG);
            boolean refreshedDialog = arbiter.tryDisplay(player, ActionbarPriority.DIALOG);
            boolean wayfinderWhileDialog = arbiter.tryDisplay(player, ActionbarPriority.WAYFINDER);

            // Assert
            assertThat(firstDialog).isTrue();
            assertThat(refreshedDialog).isTrue();
            assertThat(wayfinderWhileDialog).isFalse();

            // Act
            arbiter.forget(player);
            boolean wayfinderAfterForget = arbiter.tryDisplay(player, ActionbarPriority.WAYFINDER);

            // Assert
            assertThat(wayfinderAfterForget).isTrue();
        }
    }

    @Nested
    class Window {

        @Test
        void lowerPrioritiesCanDisplayAfterTheWindowExpires() {
            // Arrange
            AtomicLong clock = new AtomicLong(1L);
            ActionbarArbiter arbiter = new ActionbarArbiter(clock::get, blockers());
            UUID player = UUID.randomUUID();
            boolean ability = arbiter.tryDisplay(player, ActionbarPriority.ABILITY);

            // Act
            clock.addAndGet(1_000_000_000L);
            boolean wayfinder = arbiter.tryDisplay(player, ActionbarPriority.WAYFINDER);

            // Assert
            assertThat(ability).isTrue();
            assertThat(wayfinder).isTrue();
        }
    }

    @Nested
    class Feedback {

        @Test
        void menuFeedbackStaysReadableForThreeSecondsBeforeTheWayfinderReturns() {
            // Arrange
            AtomicLong clock = new AtomicLong(1L);
            ActionbarArbiter arbiter = new ActionbarArbiter(clock::get, blockers());
            UUID player = UUID.randomUUID();

            // Act
            boolean wayfinder = arbiter.tryDisplay(player, ActionbarPriority.WAYFINDER);
            boolean feedback = arbiter.tryDisplay(player, ActionbarPriority.FEEDBACK);
            clock.addAndGet(2_000_000_000L);
            boolean wayfinderDuringFeedback = arbiter.tryDisplay(player, ActionbarPriority.WAYFINDER);
            boolean dialog = arbiter.tryDisplay(player, ActionbarPriority.DIALOG);

            // Assert
            assertThat(wayfinder).isTrue();
            assertThat(feedback).isTrue();
            assertThat(wayfinderDuringFeedback).isFalse();
            assertThat(dialog).isTrue();

            // Act
            clock.addAndGet(1_000_000_000L);
            boolean feedbackAgain = arbiter.tryDisplay(player, ActionbarPriority.FEEDBACK);
            clock.addAndGet(3_000_000_000L);
            boolean wayfinderAfterwards = arbiter.tryDisplay(player, ActionbarPriority.WAYFINDER);

            // Assert
            assertThat(feedbackAgain).isTrue();
            assertThat(wayfinderAfterwards).isTrue();
        }

        @Test
        void abilityCountdownPausesOnlyOneSecondForMenuFeedback() {
            // Arrange
            AtomicLong clock = new AtomicLong(1L);
            ActionbarArbiter arbiter = new ActionbarArbiter(clock::get, blockers());
            UUID player = UUID.randomUUID();

            // Act
            boolean ability = arbiter.tryDisplay(player, ActionbarPriority.ABILITY);
            boolean feedback = arbiter.tryDisplay(player, ActionbarPriority.FEEDBACK);
            clock.addAndGet(500_000_000L);
            boolean abilityDuringFeedback = arbiter.tryDisplay(player, ActionbarPriority.ABILITY);
            clock.addAndGet(500_000_000L);
            boolean abilityAfterFeedback = arbiter.tryDisplay(player, ActionbarPriority.ABILITY);
            boolean wayfinder = arbiter.tryDisplay(player, ActionbarPriority.WAYFINDER);

            // Assert
            assertThat(ability).isTrue();
            assertThat(feedback).isTrue();
            assertThat(abilityDuringFeedback).isFalse();
            assertThat(abilityAfterFeedback).isTrue();
            assertThat(wayfinder).isFalse();
        }
    }

    @Nested
    class Blockers {

        @Test
        void canHoldTheActionBarForLowerPriorities() {
            // Arrange
            UUID talking = UUID.randomUUID();
            ActionbarBlocker conversation = (playerId, priority) ->
                    playerId.equals(talking) && priority != ActionbarPriority.DIALOG;
            ActionbarArbiter arbiter = new ActionbarArbiter(new AtomicLong(1L)::get, blockers(conversation));

            // Act
            boolean wayfinder = arbiter.tryDisplay(talking, ActionbarPriority.WAYFINDER);
            boolean ability = arbiter.tryDisplay(talking, ActionbarPriority.ABILITY);
            boolean dialog = arbiter.tryDisplay(talking, ActionbarPriority.DIALOG);
            boolean otherPlayer = arbiter.tryDisplay(UUID.randomUUID(), ActionbarPriority.WAYFINDER);

            // Assert
            assertThat(wayfinder).isFalse();
            assertThat(ability).isFalse();
            assertThat(dialog).isTrue();
            assertThat(otherPlayer).isTrue();
        }
    }

    private static ObjectProvider<ActionbarBlocker> blockers(ActionbarBlocker... blockers) {
        DefaultListableBeanFactory beans = new DefaultListableBeanFactory();
        for (int index = 0; index < blockers.length; index++) {
            beans.registerSingleton("blocker" + index, blockers[index]);
        }
        return beans.getBeanProvider(ActionbarBlocker.class);
    }
}
