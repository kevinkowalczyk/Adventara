package io.github.kevinkowalczyk.adventara.dialogue.application.service;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.dialogue.domain.model.Dialogue;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueId;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueAction;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueChoice;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueNode;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.Condition;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.ConditionContext;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.EncounterCondition;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.QuestCondition;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.SkillCondition;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryDialogueDefinitions;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class DialogueQuestMenuQueryServiceTest {

    private static final NpcId NPC = NpcId.of("farmer");
    private static final ConditionContext EMPTY = new ConditionContext(Map.of(), List.of(), Map.of());
    private final InMemoryDialogueDefinitions definitions = new InMemoryDialogueDefinitions();
    private final DialogueQuestMenuQueryService query = new DialogueQuestMenuQueryService(definitions);

    @Test
    void isReachable_ShouldFindVisibleMenuThroughNavigationAndCycles() {
        definitions.put(NPC, dialogue("farmer_help", 0, Map.of(
                "start", node(choice("details", null)),
                "details", node(choice("start", null), choice(null, DialogueAction.OPEN_QUESTS)))));

        assertThat(query.isReachable(EMPTY, NPC)).isTrue();
        assertThat(query.isReachable(EMPTY, NpcId.of("other_npc"))).isFalse();
    }

    @Test
    void isReachable_ShouldUseOnlyPriorityWinningEligibleDialogue() {
        Dialogue fallback = dialogue("fallback", 0, Map.of(
                "start", node(choice(null, DialogueAction.OPEN_QUESTS))));
        Dialogue selected = dialogue("selected", 10, Map.of(
                "start", node(choice(null, DialogueAction.CLOSE))));
        definitions.put(NPC, fallback, selected);

        assertThat(query.isReachable(EMPTY, NPC)).isFalse();
    }

    @Test
    void isReachable_ShouldRespectDialogueConditions() {
        definitions.put(NPC, new Dialogue(DialogueId.of("restricted"), "start", Map.of(
                "start", node(choice(null, DialogueAction.OPEN_QUESTS))),
                List.of(new QuestCondition(QuestId.of("timber"), QuestStatus.COMPLETED)), 0));

        assertThat(query.isReachable(EMPTY, NPC)).isFalse();
        var completed = new ConditionContext(
                Map.of(QuestId.of("timber"), QuestStatus.COMPLETED), List.of(), Map.of());
        assertThat(query.isReachable(completed, NPC)).isTrue();
    }

    @ParameterizedTest
    @MethodSource("unmetConditions")
    void isReachable_ShouldRespectConditionsOnNavigationAndMenuChoice(Condition condition) {
        definitions.put(NPC, dialogue("hidden", 0, Map.of(
                "start", node(new DialogueChoice("Hidden branch", "details", null, null,
                        null, List.of(condition)), new DialogueChoice("Hidden menu", null,
                        null, null, DialogueAction.OPEN_QUESTS, List.of(condition))),
                "details", node(choice(null, DialogueAction.OPEN_QUESTS)))));

        assertThat(query.isReachable(EMPTY, NPC)).isFalse();
    }

    @Test
    void isReachable_ShouldIgnoreDisconnectedNodesAndMissingNavigationTargets() {
        definitions.put(NPC, dialogue("broken", 0, Map.of(
                "start", node(choice("missing", null)),
                "disconnected", node(choice(null, DialogueAction.OPEN_QUESTS)))));

        assertThat(query.isReachable(EMPTY, NPC)).isFalse();
    }

    @ParameterizedTest
    @MethodSource("actions")
    void isReachable_ShouldNotCrossActionsOrTreatNextAsExecutedMenuAction(DialogueAction action) {
        definitions.put(NPC, dialogue("actions", 0, Map.of(
                "start", node(choice("details", action)),
                "details", node(choice(null, DialogueAction.OPEN_QUESTS)))));

        assertThat(query.isReachable(EMPTY, NPC)).isFalse();
    }

    @Test
    void isReachable_ShouldRejectMissingStartNode() {
        definitions.put(NPC, dialogue("broken", 0, Map.of(
                "other", node(choice(null, DialogueAction.OPEN_QUESTS)))));

        assertThat(query.isReachable(EMPTY, NPC)).isFalse();
    }

    private static Stream<Condition> unmetConditions() {
        return Stream.of(new QuestCondition(QuestId.of("earlier"), QuestStatus.COMPLETED),
                new SkillCondition(SkillType.MINING, 3),
                new EncounterCondition(EncounterId.of("farmer_rescue"), EncounterStatus.COMPLETED));
    }

    private static Stream<DialogueAction> actions() {
        return Stream.of(DialogueAction.values());
    }

    private static Dialogue dialogue(String dialogueId, int priority, Map<String, DialogueNode> nodes) {
        return new Dialogue(DialogueId.of(dialogueId), "start", nodes, List.of(), priority);
    }

    private static DialogueNode node(DialogueChoice... choices) {
        return new DialogueNode("Conversation", List.of(choices));
    }

    private static DialogueChoice choice(String next, DialogueAction action) {
        return new DialogueChoice("Continue", next, null, null, action, List.of());
    }
}
