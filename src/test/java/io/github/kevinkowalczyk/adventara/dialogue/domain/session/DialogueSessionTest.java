package io.github.kevinkowalczyk.adventara.dialogue.domain.session;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.dialogue.domain.model.Dialogue;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueId;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueAction;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueChoice;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueNode;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class DialogueSessionTest {
    private static final DialogueInput FORWARD = new DialogueInput(true, false, false, false);
    private static final DialogueInput BACKWARD = new DialogueInput(false, true, false, false);
    private static final DialogueInput JUMP = new DialogueInput(false, false, true, false);
    private static final DialogueInput SNEAK = new DialogueInput(false, false, false, true);

    private static DialogueChoice choice(String text) {
        return new DialogueChoice(text, null, null, DialogueAction.CLOSE);
    }

    private static DialogueSession session(DialogueInput held, DialogueChoice... choices) {
        DialogueNode node = new DialogueNode("Hello", List.of(choices));
        Dialogue dialogue = new Dialogue(DialogueId.of("d"), "start", Map.of("start", node));
        return DialogueSession.begin(UUID.randomUUID(), NpcId.of("npc"), "Miner", dialogue, node, held);
    }

    @Nested
    class Transition {

        @Test
        void ignoresKeysThatWereAlreadyHeldAtTheStart() {
            // Arrange
            DialogueSession session = session(JUMP, choice("A"));

            // Act
            InputTransition heldJump = session.transition(JUMP);
            InputTransition freshJump = session.withInput(DialogueInput.NONE).transition(JUMP);

            // Assert
            assertThat(heldJump).isEqualTo(InputTransition.NONE);
            assertThat(freshJump).isEqualTo(InputTransition.CONFIRM);
        }

        @Test
        void prefersLeaveOverConfirmOverMovement() {
            // Arrange
            DialogueSession session = session(DialogueInput.NONE, choice("A"));
            DialogueInput all = new DialogueInput(true, false, true, true);

            // Act
            InputTransition leave = session.transition(all);
            InputTransition confirm = session.transition(new DialogueInput(true, false, true, false));
            InputTransition up = session.transition(FORWARD);
            InputTransition down = session.transition(BACKWARD);
            InputTransition sneak = session.transition(SNEAK);

            // Assert
            assertThat(leave).isEqualTo(InputTransition.LEAVE);
            assertThat(confirm).isEqualTo(InputTransition.CONFIRM);
            assertThat(up).isEqualTo(InputTransition.MOVE_UP);
            assertThat(down).isEqualTo(InputTransition.MOVE_DOWN);
            assertThat(sneak).isEqualTo(InputTransition.LEAVE);
        }

        @Test
        void cancelsSimultaneousUpAndDown() {
            // Arrange
            DialogueSession session = session(DialogueInput.NONE, choice("A"));

            // Act
            InputTransition transition = session.transition(new DialogueInput(true, true, false, false));

            // Assert
            assertThat(transition).isEqualTo(InputTransition.NONE);
        }
    }

    @Nested
    class SelectionAfter {

        @Test
        void wrapsAroundTheChoices() {
            // Arrange
            DialogueSession session = session(DialogueInput.NONE, choice("A"), choice("B"), choice("C"));

            // Act
            int wrappedUp = session.selectionAfter(-1);
            int wrappedDown = session.withSelection(2).selectionAfter(1);

            // Assert
            assertThat(wrappedUp).isEqualTo(2);
            assertThat(wrappedDown).isZero();
        }

        @Test
        void keepsTheIndexWithoutChoices() {
            // Act
            int selection = session(DialogueInput.NONE).selectionAfter(1);

            // Assert
            assertThat(selection).isZero();
        }
    }

    @Nested
    class AtNode {

        @Test
        void advancesTheRevisionAndResetsTheSelection() {
            // Arrange
            DialogueSession session = session(DialogueInput.NONE, choice("A"), choice("B")).withSelection(1);
            DialogueNode next = new DialogueNode("Next", List.of(choice("C")));

            // Act
            DialogueSession moved = session.atNode("other", next);

            // Assert
            assertThat(moved.revision()).isEqualTo(1);
            assertThat(moved.selectedIndex()).isZero();
            assertThat(moved.nodeKey()).isEqualTo("other");
            assertThat(moved.visibleNode()).isSameAs(next);
            assertThat(moved.id()).isEqualTo(session.id());
        }
    }

    @Nested
    class WithVisibleNode {

        @Test
        void keepsTheRevision() {
            // Arrange
            DialogueSession session = session(DialogueInput.NONE, choice("A"), choice("B"));

            // Act
            DialogueSession refreshed = session.withVisibleNode(
                    new DialogueNode("Hello", List.of(choice("A"))), 0);

            // Assert
            assertThat(refreshed.revision()).isEqualTo(session.revision());
        }
    }
}
