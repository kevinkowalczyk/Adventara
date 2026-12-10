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

    @Test
    void transition_ShouldIgnoreKeysThatWereAlreadyHeldAtTheStart() {
        DialogueSession session = session(JUMP, choice("A"));

        assertThat(session.transition(JUMP)).isEqualTo(InputTransition.NONE);
        assertThat(session.withInput(DialogueInput.NONE).transition(JUMP))
                .isEqualTo(InputTransition.CONFIRM);
    }

    @Test
    void transition_ShouldPreferLeaveOverConfirmOverMovement() {
        DialogueSession session = session(DialogueInput.NONE, choice("A"));
        DialogueInput all = new DialogueInput(true, false, true, true);

        assertThat(session.transition(all)).isEqualTo(InputTransition.LEAVE);
        assertThat(session.transition(new DialogueInput(true, false, true, false)))
                .isEqualTo(InputTransition.CONFIRM);
        assertThat(session.transition(FORWARD)).isEqualTo(InputTransition.MOVE_UP);
        assertThat(session.transition(BACKWARD)).isEqualTo(InputTransition.MOVE_DOWN);
        assertThat(session.transition(SNEAK)).isEqualTo(InputTransition.LEAVE);
    }

    @Test
    void transition_ShouldCancelSimultaneousUpAndDown() {
        DialogueSession session = session(DialogueInput.NONE, choice("A"));

        assertThat(session.transition(new DialogueInput(true, true, false, false)))
                .isEqualTo(InputTransition.NONE);
    }

    @Test
    void selectionAfter_ShouldWrapAroundTheChoices() {
        DialogueSession session = session(DialogueInput.NONE, choice("A"), choice("B"), choice("C"));

        assertThat(session.selectionAfter(-1)).isEqualTo(2);
        assertThat(session.withSelection(2).selectionAfter(1)).isZero();
    }

    @Test
    void selectionAfter_ShouldKeepTheIndexWithoutChoices() {
        assertThat(session(DialogueInput.NONE).selectionAfter(1)).isZero();
    }

    @Test
    void atNode_ShouldAdvanceTheRevisionAndResetTheSelection() {
        DialogueSession session = session(DialogueInput.NONE, choice("A"), choice("B")).withSelection(1);
        DialogueNode next = new DialogueNode("Next", List.of(choice("C")));

        DialogueSession moved = session.atNode("other", next);

        assertThat(moved.revision()).isEqualTo(1);
        assertThat(moved.selectedIndex()).isZero();
        assertThat(moved.nodeKey()).isEqualTo("other");
        assertThat(moved.visibleNode()).isSameAs(next);
        assertThat(moved.id()).isEqualTo(session.id());
    }

    @Test
    void withVisibleNode_ShouldKeepTheRevision() {
        DialogueSession session = session(DialogueInput.NONE, choice("A"), choice("B"));

        DialogueSession refreshed = session.withVisibleNode(
                new DialogueNode("Hello", List.of(choice("A"))), 0);

        assertThat(refreshed.revision()).isEqualTo(session.revision());
    }
}
