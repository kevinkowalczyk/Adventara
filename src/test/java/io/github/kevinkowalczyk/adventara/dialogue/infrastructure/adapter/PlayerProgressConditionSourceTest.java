package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.adapter;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.PlayerEncounterStatuses;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

import io.github.kevinkowalczyk.adventara.dialogue.domain.model.Dialogue;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueId;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueChoice;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueNode;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.Condition;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.ConditionContext;
import io.github.kevinkowalczyk.adventara.dialogue.domain.selection.DialogueSelector;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.EncounterCondition;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.QuestCondition;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.SkillCondition;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueAction;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterStatusQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillSnapshot;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillSnapshotQuery;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PlayerProgressConditionSourceTest {

    private static final UUID PLAYER_ID = UUID.fromString("20c5d22b-2f4c-42fa-97db-e8dd2eb22152");
    private static final QuestId MATERIALS_QUEST = QuestId.of("miners_materials");
    private static final QuestId TOOLS_QUEST = QuestId.of("the_miners_spare_tools");

    @Mock private SkillSnapshotQuery skillService;
    @Mock private QuestStatusQuery statusService;
    @Mock private EncounterStatusQuery encounterStatusService;

    private final DialogueSelector selector = new DialogueSelector();
    private PlayerProgressConditionSource conditions;

    @BeforeEach
    void setUp() {
        conditions = new PlayerProgressConditionSource(skillService, statusService, encounterStatusService);
        lenient().when(encounterStatusService.allFor(PLAYER_ID))
                .thenReturn(PlayerEncounterStatuses.empty(PLAYER_ID));
    }

    @Nested
    class PlayerChoices {

        @Test
        void keepsUnconditionalAndEligibleChoicesInConfiguredOrder() {
            // Arrange
            DialogueChoice unconditional = choice("Leave");
            DialogueChoice eligible = choice("Help",
                    questStatus(MATERIALS_QUEST, QuestStatus.LOCKED), skillLevel(SkillType.COMBAT, 3));
            DialogueChoice wrongQuestStatus = choice("Finished",
                    questStatus(MATERIALS_QUEST, QuestStatus.COMPLETED));
            DialogueNode node = node(unconditional, wrongQuestStatus, eligible);
            givenPlayerProgress(Map.of(MATERIALS_QUEST, QuestStatus.LOCKED), skill(SkillType.COMBAT, 3));

            // Act
            List<DialogueChoice> visibleChoices = getPlayerChoices(node);

            // Assert
            assertThat(visibleChoices)
                    .as("unconditional and fully eligible choices should remain in their configured order")
                    .containsExactly(unconditional, eligible);
        }

        @Test
        void treatsMissingQuestStatusAsLocked() {
            // Arrange
            DialogueChoice locked = choice("Accept", questStatus(MATERIALS_QUEST, QuestStatus.LOCKED));
            DialogueChoice active = choice("Progress", questStatus(MATERIALS_QUEST, QuestStatus.ACTIVE));
            givenPlayerProgress(Map.of());

            // Act
            List<DialogueChoice> visibleChoices = getPlayerChoices(node(locked, active));

            // Assert
            assertThat(visibleChoices)
                    .as("an unrecorded quest should offer its locked choice, but not its active choice")
                    .containsExactly(locked);
        }

        @Test
        void requiresTheRightSkillAtTheMinimumLevel() {
            // Arrange
            DialogueChoice exactLevel = choice("Help", skillLevel(SkillType.COMBAT, 3));
            DialogueChoice higherLevel = choice("Expert help", skillLevel(SkillType.COMBAT, 4));
            DialogueChoice wrongSkill = choice("Mining help", skillLevel(SkillType.MINING, 3));
            givenPlayerProgress(Map.of(), skill(SkillType.COMBAT, 3));

            // Act
            List<DialogueChoice> visibleChoices = getPlayerChoices(node(exactLevel, higherLevel, wrongSkill));

            // Assert
            assertThat(visibleChoices)
                    .as("the required skill should match and its level threshold should be inclusive")
                    .containsExactly(exactLevel);
        }

        @Test
        void hidesChoiceWhenOneOfSeveralConditionsFails() {
            // Arrange
            DialogueChoice conditional = choice("Help",
                    questStatus(MATERIALS_QUEST, QuestStatus.LOCKED), skillLevel(SkillType.COMBAT, 3));
            givenPlayerProgress(Map.of(MATERIALS_QUEST, QuestStatus.LOCKED), skill(SkillType.COMBAT, 2));

            // Act
            List<DialogueChoice> visibleChoices = getPlayerChoices(node(conditional));

            // Assert
            assertThat(visibleChoices)
                    .as("a matching quest status should not bypass a failed skill requirement")
                    .isEmpty();
        }

        @ParameterizedTest
        @EnumSource(EncounterStatus.class)
        void matchesEncounterStatusAndKeepsConfiguredOrder(EncounterStatus status) {
            // Arrange
            DialogueChoice leave = choice("Leave");
            DialogueChoice incomplete = choice("Help",
                    new EncounterCondition(EncounterId.of("farmer_rescue"), EncounterStatus.INCOMPLETE));
            DialogueChoice failed = choice("Try again",
                    new EncounterCondition(EncounterId.of("farmer_rescue"), EncounterStatus.FAILED));
            DialogueChoice completed = choice("Thank you",
                    new EncounterCondition(EncounterId.of("farmer_rescue"), EncounterStatus.COMPLETED));
            givenPlayerProgress(Map.of());
            when(encounterStatusService.allFor(PLAYER_ID))
                    .thenReturn(new PlayerEncounterStatuses(PLAYER_ID, Map.of(EncounterId.of("farmer_rescue"), status)));

            // Act
            var choices = getPlayerChoices(node(incomplete, failed, leave, completed));

            // Assert
            switch (status) {
                case INCOMPLETE -> assertThat(choices).containsExactly(incomplete, leave);
                case FAILED -> assertThat(choices).containsExactly(failed, leave);
                case COMPLETED -> assertThat(choices).containsExactly(leave, completed);
            }
        }

        @Test
        void reevaluatesUpdatedEncounterProgress() {
            // Arrange
            DialogueChoice completed = choice("Thank you",
                    new EncounterCondition(EncounterId.of("farmer_rescue"), EncounterStatus.COMPLETED));
            givenPlayerProgress(Map.of());
            when(encounterStatusService.allFor(PLAYER_ID)).thenReturn(
                    new PlayerEncounterStatuses(PLAYER_ID, Map.of(EncounterId.of("farmer_rescue"), EncounterStatus.INCOMPLETE)),
                    new PlayerEncounterStatuses(PLAYER_ID, Map.of(EncounterId.of("farmer_rescue"), EncounterStatus.COMPLETED)));

            // Act
            var before = getPlayerChoices(node(completed));
            var after = getPlayerChoices(node(completed));

            // Assert
            assertThat(before).isEmpty();
            assertThat(after).containsExactly(completed);
        }
    }

    @Nested
    class PlayerDialogue {

        @Test
        void choosesTheHighestPriorityAmongMatchingDialogues() {
            // Arrange
            Dialogue fallback = dialogue("miner_intro", 0);
            Dialogue tools = dialogue("miner_tools", 10,
                    questStatus(MATERIALS_QUEST, QuestStatus.COMPLETED));
            Dialogue unavailable = dialogue("miner_watch", 20,
                    questStatus(TOOLS_QUEST, QuestStatus.COMPLETED));
            givenPlayerProgress(Map.of(MATERIALS_QUEST, QuestStatus.COMPLETED));

            // Act
            Optional<Dialogue> selected = getPlayerDialogue(List.of(fallback, unavailable, tools));

            // Assert
            assertThat(selected)
                    .as("the highest priority eligible dialogue should win even when a higher one is unavailable")
                    .contains(tools);
        }

        @Test
        void usesFallbackWhenProgressionConditionIsUnmet() {
            // Arrange
            Dialogue fallback = dialogue("miner_intro", 0);
            Dialogue tools = dialogue("miner_tools", 10,
                    questStatus(MATERIALS_QUEST, QuestStatus.COMPLETED));
            givenPlayerProgress(Map.of(MATERIALS_QUEST, QuestStatus.ACTIVE));

            // Act
            Optional<Dialogue> selected = getPlayerDialogue(List.of(tools, fallback));

            // Assert
            assertThat(selected)
                    .as("an unmet progression condition should leave the default dialogue available")
                    .contains(fallback);
        }

        @Test
        void requiresEveryTopLevelCondition() {
            // Arrange
            Dialogue watch = dialogue("miner_watch", 20,
                    questStatus(TOOLS_QUEST, QuestStatus.COMPLETED),
                    skillLevel(SkillType.COMBAT, 3));
            givenPlayerProgress(Map.of(TOOLS_QUEST, QuestStatus.COMPLETED), skill(SkillType.COMBAT, 2));

            // Act
            Optional<Dialogue> selected = getPlayerDialogue(List.of(watch));

            // Assert
            assertThat(selected)
                    .as("the NPC should have no matching dialogue while its skill condition is unmet")
                    .isEmpty();
        }

        @Test
        void returnsEmptyWhenNoCandidatesExist() {
            // Arrange
            givenPlayerProgress(Map.of());

            // Act
            Optional<Dialogue> selected = getPlayerDialogue(List.of());

            // Assert
            assertThat(selected)
                    .as("an NPC without configured dialogues should have no selection")
                    .isEmpty();
        }

        @ParameterizedTest
        @EnumSource(EncounterStatus.class)
        void selectsHighestPriorityMatchingEncounterStatus(EncounterStatus status) {
            // Arrange
            Dialogue fallback = dialogue("fallback", 0);
            Dialogue matching = dialogue("matching", 10,
                    new EncounterCondition(EncounterId.of("farmer_rescue"), status));
            Dialogue unrelated = dialogue("unrelated", 20,
                    new EncounterCondition(EncounterId.of("other_rescue"), status));
            givenPlayerProgress(Map.of());
            when(encounterStatusService.allFor(PLAYER_ID))
                    .thenReturn(new PlayerEncounterStatuses(PLAYER_ID, Map.of(EncounterId.of("farmer_rescue"), status)));

            // Act
            var selected = getPlayerDialogue(List.of(fallback, unrelated, matching));

            // Assert
            assertThat(selected).contains(matching);
        }
    }

    @Nested
    class EncounterConditions {

        @ParameterizedTest
        @EnumSource(EncounterStatus.class)
        void hidesConditionalChoicesAndUsesFallbackWhenEncounterStatusIsMissing(EncounterStatus status) {
            // Arrange
            Dialogue fallback = dialogue("fallback", 0);
            Dialogue conditional = dialogue("conditional", 10,
                    new EncounterCondition(EncounterId.of("farmer_rescue"), status));
            DialogueChoice leave = choice("Leave");
            DialogueChoice conditionalChoice = choice("Help",
                    new EncounterCondition(EncounterId.of("farmer_rescue"), status));
            givenPlayerProgress(Map.of());
            when(encounterStatusService.allFor(PLAYER_ID)).thenReturn(new PlayerEncounterStatuses(PLAYER_ID, Map.of()));

            // Act
            var selected = getPlayerDialogue(List.of(conditional, fallback));
            var choices = getPlayerChoices(node(conditionalChoice, leave));

            // Assert
            assertThat(selected).contains(fallback);
            assertThat(choices).containsExactly(leave);
        }

        @Test
        void doesNotBypassQuestAndSkillConditions() {
            // Arrange
            Condition encounter = new EncounterCondition(EncounterId.of("farmer_rescue"), EncounterStatus.COMPLETED);
            DialogueChoice eligible = choice("Continue", encounter,
                    questStatus(MATERIALS_QUEST, QuestStatus.COMPLETED), skillLevel(SkillType.COMBAT, 3));
            DialogueChoice wrongQuest = choice("Other quest", encounter,
                    questStatus(TOOLS_QUEST, QuestStatus.COMPLETED));
            DialogueChoice wrongSkill = choice("Expert", encounter, skillLevel(SkillType.COMBAT, 4));
            Dialogue unavailable = dialogue("unavailable", 20, encounter,
                    skillLevel(SkillType.COMBAT, 4));
            givenPlayerProgress(Map.of(MATERIALS_QUEST, QuestStatus.COMPLETED), skill(SkillType.COMBAT, 3));
            when(encounterStatusService.allFor(PLAYER_ID))
                    .thenReturn(new PlayerEncounterStatuses(PLAYER_ID, Map.of(EncounterId.of("farmer_rescue"), EncounterStatus.COMPLETED)));

            // Act
            var choices = getPlayerChoices(node(wrongQuest, eligible, wrongSkill));
            var selected = getPlayerDialogue(List.of(unavailable));

            // Assert
            assertThat(choices).containsExactly(eligible);
            assertThat(selected).isEmpty();
        }
    }

    @Nested
    class Snapshot {

        @Test
        void capturesImmutableSkillValuesForOneReadOnlyEvaluation() {
            // Arrange
            Skill mutableSkill = skill(SkillType.COMBAT, 3);
            givenPlayerProgress(Map.of(MATERIALS_QUEST, QuestStatus.COMPLETED), mutableSkill);
            when(encounterStatusService.allFor(PLAYER_ID))
                    .thenReturn(new PlayerEncounterStatuses(PLAYER_ID, Map.of(EncounterId.of("farmer_rescue"), EncounterStatus.FAILED)));

            // Act
            ConditionContext context = conditions.snapshot(PLAYER_ID);
            mutableSkill.setLevel(5);

            // Assert
            assertThat(context.questStatuses())
                    .containsEntry(MATERIALS_QUEST, QuestStatus.COMPLETED);
            assertThat(context.skills())
                    .containsExactly(new SkillSnapshot(3, 0, SkillType.COMBAT));
            assertThat(skillLevel(SkillType.COMBAT, 4).isMet(context))
                    .as("later skill mutations must not change the captured condition result")
                    .isFalse();
            assertThat(context.encounterStatuses())
                    .containsEntry(EncounterId.of("farmer_rescue"), EncounterStatus.FAILED);
            verify(statusService).allFor(PLAYER_ID);
            verify(skillService).snapshotsOf(PLAYER_ID);
            verify(encounterStatusService).allFor(PLAYER_ID);
        }
    }

    private List<DialogueChoice> getPlayerChoices(DialogueNode node) {
        return selector.availableChoices(conditions.snapshot(PLAYER_ID), node);
    }

    private Optional<Dialogue> getPlayerDialogue(List<Dialogue> candidates) {
        return selector.select(conditions.snapshot(PLAYER_ID), candidates);
    }

    private void givenPlayerProgress(Map<QuestId, QuestStatus> questStatuses, Skill... skills) {
        when(statusService.allFor(PLAYER_ID)).thenReturn(new PlayerQuestStatuses(PLAYER_ID, questStatuses));
        when(skillService.snapshotsOf(PLAYER_ID)).thenAnswer(call ->
                java.util.Arrays.stream(skills).map(Skill::snapshot).toList());
    }

    private static Dialogue dialogue(String dialogueId, int priority, Condition... conditions) {
        return new Dialogue(DialogueId.of(dialogueId), "greeting", Map.of(), List.of(conditions), priority);
    }

    private static DialogueNode node(DialogueChoice... choices) {
        return new DialogueNode("Can you help?", List.of(choices));
    }

    private static DialogueChoice choice(String text, Condition... conditions) {
        return new DialogueChoice(text, null, null, DialogueAction.CLOSE, List.of(conditions));
    }

    private static QuestCondition questStatus(QuestId questId, QuestStatus status) {
        return new QuestCondition(questId, status);
    }

    private static SkillCondition skillLevel(SkillType skillType, int level) {
        return new SkillCondition(skillType, level);
    }

    private static Skill skill(SkillType skillType, int level) {
        return new Skill(level, 0, skillType);
    }
}
