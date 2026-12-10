package io.github.kevinkowalczyk.adventara.dialogue.domain.selection;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.dialogue.domain.model.Dialogue;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueId;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueAction;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueChoice;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueNode;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.Condition;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.ConditionContext;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.QuestCondition;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DialogueSelectorTest {
    private final DialogueSelector selector = new DialogueSelector();
    private final ConditionContext context = new ConditionContext(
            Map.of(QuestId.of("quest"), QuestStatus.COMPLETED), List.of(), Map.of());

    private static Dialogue dialogue(String dialogueId, int priority, Condition... conditions) {
        return new Dialogue(DialogueId.of(dialogueId), "start", Map.of(), List.of(conditions), priority);
    }

    @Test
    void select_ShouldKeepTheFirstCandidateAmongEqualPriorities() {
        Dialogue first = dialogue("first", 5);
        Dialogue second = dialogue("second", 5);
        Dialogue lower = dialogue("lower", 1);

        assertThat(selector.select(context, List.of(lower, first, second))).contains(first);
        assertThat(selector.select(context, List.of(second, first))).contains(second);
    }

    @Test
    void select_ShouldIgnoreUnavailableDialoguesEvenWithHigherPriority() {
        Dialogue unavailable = dialogue("blocked", 9, new QuestCondition(QuestId.of("quest"), QuestStatus.ACTIVE));
        Dialogue available = dialogue("open", 1, new QuestCondition(QuestId.of("quest"), QuestStatus.COMPLETED));

        assertThat(selector.select(context, List.of(unavailable, available))).contains(available);
    }

    @Test
    void visibleNode_ShouldKeepTextAndOnlyAvailableChoices() {
        DialogueChoice leave = new DialogueChoice("Leave", null, null, DialogueAction.CLOSE, List.of());
        DialogueChoice hidden = new DialogueChoice("Hidden", null, null, DialogueAction.CLOSE,
                List.of(new QuestCondition(QuestId.of("quest"), QuestStatus.LOCKED)));

        DialogueNode visible = selector.visibleNode(context, new DialogueNode("Hello", List.of(hidden, leave)));

        assertThat(visible.text()).isEqualTo("Hello");
        assertThat(visible.choices()).containsExactly(leave);
    }
}
