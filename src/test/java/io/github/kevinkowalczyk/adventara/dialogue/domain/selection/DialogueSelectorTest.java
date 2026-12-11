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
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class DialogueSelectorTest {
    private final DialogueSelector selector = new DialogueSelector();
    private final ConditionContext context = new ConditionContext(
            Map.of(QuestId.of("quest"), QuestStatus.COMPLETED), List.of(), Map.of());

    private static Dialogue dialogue(String dialogueId, int priority, Condition... conditions) {
        return new Dialogue(DialogueId.of(dialogueId), "start", Map.of(), List.of(conditions), priority);
    }

    @Nested
    class Select {

        @Test
        void keepsTheFirstCandidateAmongEqualPriorities() {
            // Arrange
            Dialogue first = dialogue("first", 5);
            Dialogue second = dialogue("second", 5);
            Dialogue lower = dialogue("lower", 1);

            // Act
            var selectedFromThree = selector.select(context, List.of(lower, first, second));
            var selectedFromTwo = selector.select(context, List.of(second, first));

            // Assert
            assertThat(selectedFromThree).contains(first);
            assertThat(selectedFromTwo).contains(second);
        }

        @Test
        void ignoresUnavailableDialoguesEvenWithHigherPriority() {
            // Arrange
            Dialogue unavailable = dialogue("blocked", 9, new QuestCondition(QuestId.of("quest"), QuestStatus.ACTIVE));
            Dialogue available = dialogue("open", 1, new QuestCondition(QuestId.of("quest"), QuestStatus.COMPLETED));

            // Act
            var selected = selector.select(context, List.of(unavailable, available));

            // Assert
            assertThat(selected).contains(available);
        }
    }

    @Nested
    class VisibleNode {

        @Test
        void keepsTextAndOnlyAvailableChoices() {
            // Arrange
            DialogueChoice leave = new DialogueChoice("Leave", null, null, DialogueAction.CLOSE, List.of());
            DialogueChoice hidden = new DialogueChoice("Hidden", null, null, DialogueAction.CLOSE,
                    List.of(new QuestCondition(QuestId.of("quest"), QuestStatus.LOCKED)));

            // Act
            DialogueNode visible = selector.visibleNode(context, new DialogueNode("Hello", List.of(hidden, leave)));

            // Assert
            assertThat(visible.text()).isEqualTo("Hello");
            assertThat(visible.choices()).containsExactly(leave);
        }
    }
}
