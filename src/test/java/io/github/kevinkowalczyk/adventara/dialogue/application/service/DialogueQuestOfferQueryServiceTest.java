package io.github.kevinkowalczyk.adventara.dialogue.application.service;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.PlayerEncounterStatuses;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.dialogue.application.model.DialogueQuestOffer;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound.DialogueDefinitionSource;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.Dialogue;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueId;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueAction;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueChoice;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueNode;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.Condition;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.EncounterCondition;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.QuestCondition;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.SkillCondition;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.adapter.PlayerProgressConditionSource;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterStatusQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillSnapshotQuery;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DialogueQuestOfferQueryServiceTest {

    private static final UUID PLAYER_ID = UUID.fromString("20c5d22b-2f4c-42fa-97db-e8dd2eb22152");
    private static final NpcId NPC_ID = NpcId.of("farmer");

    @Mock private DialogueDefinitionSource dialogueRepository;
    @Mock private SkillSnapshotQuery skillService;
    @Mock private QuestStatusQuery statusService;
    @Mock private EncounterStatusQuery encounterStatusService;

    private DialogueQuestOfferQueryService offerQuery;

    @BeforeEach
    void setUp() {
        offerQuery = new DialogueQuestOfferQueryService(dialogueRepository,
                new PlayerProgressConditionSource(skillService, statusService, encounterStatusService));
    }

    @Nested
    class FindReachableOffers {

        @Test
        void usesTheSelectedDialogueAndTraversesVisibleActionFreeChoices() {
            // Arrange
            Dialogue fallback = dialogue("fallback", 0, Map.of(
                    "start", node(accept(QuestId.of("wrong_dialogue_quest")))));
            Dialogue selected = dialogue("selected", 10, Map.of(
                    "start", node(
                            next("Ask what happened", "details"),
                            accept(QuestId.of("direct_offer")),
                            nextWithAction("Open quests", "unreachable_after_action", DialogueAction.OPEN_QUESTS),
                            choiceWithConditions("Hidden offer", QuestId.of("hidden_offer"),
                                    new EncounterCondition(EncounterId.of("farm_attack"), EncounterStatus.COMPLETED))),
                    "details", node(
                            accept(QuestId.of("branch_offer")),
                            next("Back", "start"),
                            next("Continue", "conclusion")),
                    "conclusion", node(accept(QuestId.of("branch_offer")), accept(QuestId.of("final_offer"))),
                    "unreachable_after_action", node(accept(QuestId.of("must_not_be_reached")))),
                    new QuestCondition(QuestId.of("supplies_quest"), QuestStatus.COMPLETED));
            when(dialogueRepository.findByNpcId(NPC_ID)).thenReturn(List.of(fallback, selected));
            givenPlayerState(
                    Map.of(QuestId.of("supplies_quest"), QuestStatus.COMPLETED),
                    List.of(new Skill(4, 0, SkillType.COMBAT)),
                    Map.of(EncounterId.of("farm_attack"), EncounterStatus.FAILED));

            // Act
            List<DialogueQuestOffer> offers = offerQuery.findReachableOffers(PLAYER_ID, NPC_ID);

            // Assert
            assertThat(offers)
                    .as("only distinct offers reachable in the selected conversation should be returned")
                    .containsExactly(
                            new DialogueQuestOffer(NPC_ID, QuestId.of("direct_offer")),
                            new DialogueQuestOffer(NPC_ID, QuestId.of("branch_offer")),
                            new DialogueQuestOffer(NPC_ID, QuestId.of("final_offer")));
            verify(statusService).allFor(PLAYER_ID);
            verify(skillService).snapshotsOf(PLAYER_ID);
            verify(encounterStatusService).allFor(PLAYER_ID);
        }

        @Test
        void includesOnlyChoicesWhoseQuestSkillAndEncounterConditionsPass() {
            // Arrange
            Dialogue dialogue = dialogue("offers", 0, Map.of(
                    "start", node(
                            choiceWithConditions("Eligible", QuestId.of("eligible"),
                                    new QuestCondition(QuestId.of("earlier"), QuestStatus.COMPLETED),
                                    new SkillCondition(SkillType.MINING, 3),
                                    new EncounterCondition(EncounterId.of("mine_attack"), EncounterStatus.FAILED)),
                            choiceWithConditions("Wrong quest state", QuestId.of("wrong_quest"),
                                    new QuestCondition(QuestId.of("earlier"), QuestStatus.ACTIVE)),
                            choiceWithConditions("Insufficient skill", QuestId.of("low_level"),
                                    new SkillCondition(SkillType.MINING, 4)),
                            choiceWithConditions("Wrong encounter result", QuestId.of("wrong_encounter"),
                                    new EncounterCondition(EncounterId.of("mine_attack"), EncounterStatus.COMPLETED)))));
            when(dialogueRepository.findByNpcId(NPC_ID)).thenReturn(List.of(dialogue));
            givenPlayerState(
                    Map.of(QuestId.of("earlier"), QuestStatus.COMPLETED),
                    List.of(new Skill(3, 0, SkillType.MINING)),
                    Map.of(EncounterId.of("mine_attack"), EncounterStatus.FAILED));

            // Act
            List<DialogueQuestOffer> offers = offerQuery.findReachableOffers(PLAYER_ID, NPC_ID);

            // Assert
            assertThat(offers).containsExactly(new DialogueQuestOffer(NPC_ID, QuestId.of("eligible")));
        }

        @Test
        void doesNotTraverseHiddenOrDisconnectedNodes() {
            // Arrange
            Dialogue dialogue = dialogue("offers", 0, Map.of(
                    "start", node(
                            nextWithConditions("Quest locked", "quest_branch",
                                    new QuestCondition(QuestId.of("earlier"), QuestStatus.COMPLETED)),
                            nextWithConditions("Skill too low", "skill_branch",
                                    new SkillCondition(SkillType.MINING, 3)),
                            nextWithConditions("Encounter not finished", "encounter_branch",
                                    new EncounterCondition(EncounterId.of("mine_attack"), EncounterStatus.COMPLETED))),
                    "quest_branch", node(accept(QuestId.of("quest_locked_offer"))),
                    "skill_branch", node(accept(QuestId.of("skill_locked_offer"))),
                    "encounter_branch", node(accept(QuestId.of("encounter_locked_offer"))),
                    "disconnected", node(accept(QuestId.of("disconnected_offer")))));
            when(dialogueRepository.findByNpcId(NPC_ID)).thenReturn(List.of(dialogue));
            givenPlayerState(
                    Map.of(QuestId.of("earlier"), QuestStatus.LOCKED),
                    List.of(new Skill(2, 0, SkillType.MINING)),
                    Map.of(EncounterId.of("mine_attack"), EncounterStatus.FAILED));

            // Act
            List<DialogueQuestOffer> offers = offerQuery.findReachableOffers(PLAYER_ID, NPC_ID);

            // Assert
            assertThat(offers)
                    .as("conditions on navigation choices and disconnected nodes must hide their offers")
                    .isEmpty();
        }

        @Test
        void returnsNpcSpecificOffersWhenTheDialogueIsShared() {
            // Arrange
            Dialogue sharedDialogue = dialogue("shared", 0, Map.of(
                    "start", node(accept(QuestId.of("shared_quest")))));
            when(dialogueRepository.findByNpcId(NpcId.of("farmer"))).thenReturn(List.of(sharedDialogue));
            when(dialogueRepository.findByNpcId(NpcId.of("miner"))).thenReturn(List.of(sharedDialogue));
            givenPlayerState(Map.of(), List.of(), Map.of());

            // Act
            List<DialogueQuestOffer> farmerOffers = offerQuery.findReachableOffers(PLAYER_ID, NpcId.of("farmer"));
            List<DialogueQuestOffer> minerOffers = offerQuery.findReachableOffers(PLAYER_ID, NpcId.of("miner"));

            // Assert
            assertThat(farmerOffers).containsExactly(new DialogueQuestOffer(NpcId.of("farmer"), QuestId.of("shared_quest")));
            assertThat(minerOffers).containsExactly(new DialogueQuestOffer(NpcId.of("miner"), QuestId.of("shared_quest")));
        }

        @Test
        void returnsEmptyWhenNoDialogueIsAvailable() {
            // Arrange
            Dialogue restricted = dialogue("restricted", 1, Map.of(
                    "start", node(accept(QuestId.of("unavailable_quest")))),
                    new QuestCondition(QuestId.of("prerequisite"), QuestStatus.COMPLETED));
            when(dialogueRepository.findByNpcId(NPC_ID)).thenReturn(List.of(restricted));
            givenPlayerState(Map.of(), List.of(), Map.of());

            // Act
            List<DialogueQuestOffer> offers = offerQuery.findReachableOffers(PLAYER_ID, NPC_ID);

            // Assert
            assertThat(offers).isEmpty();
        }

        @Test
        void doesNotFallBackToALowerPriorityDialogueWhenTheSelectedOneHasNoOffer() {
            // Arrange
            Dialogue selected = dialogue("selected", 10, Map.of(
                    "start", node(new DialogueChoice(
                            "Goodbye", null, null, null, DialogueAction.CLOSE, List.of()))));
            Dialogue lowerPriority = dialogue("lower_priority", 0, Map.of(
                    "start", node(accept(QuestId.of("unselected_offer")))));
            when(dialogueRepository.findByNpcId(NPC_ID))
                    .thenReturn(List.of(lowerPriority, selected));
            givenPlayerState(Map.of(), List.of(), Map.of());

            // Act
            List<DialogueQuestOffer> offers = offerQuery.findReachableOffers(PLAYER_ID, NPC_ID);

            // Assert
            assertThat(offers)
                    .as("offer presence must not change which dialogue the shared rules select")
                    .isEmpty();
        }

        @Test
        void returnsEmptyWithoutCapturingPlayerStateWhenTheNpcHasNoDialogues() {
            // Arrange
            when(dialogueRepository.findByNpcId(NPC_ID)).thenReturn(List.of());

            // Act
            List<DialogueQuestOffer> offers = offerQuery.findReachableOffers(PLAYER_ID, NPC_ID);

            // Assert
            assertThat(offers).isEmpty();
            verify(statusService, org.mockito.Mockito.never()).allFor(PLAYER_ID);
            verify(skillService, org.mockito.Mockito.never()).snapshotsOf(PLAYER_ID);
            verify(encounterStatusService, org.mockito.Mockito.never()).allFor(PLAYER_ID);
        }

        @Test
        void returnsAnImmutableResult() {
            // Arrange
            Dialogue dialogue = dialogue("offers", 0, Map.of(
                    "start", node(accept(QuestId.of("one_offer")))));
            when(dialogueRepository.findByNpcId(NPC_ID)).thenReturn(List.of(dialogue));
            givenPlayerState(Map.of(), List.of(), Map.of());

            // Act
            List<DialogueQuestOffer> offers = offerQuery.findReachableOffers(PLAYER_ID, NPC_ID);

            // Assert
            assertThat(offers).containsExactly(new DialogueQuestOffer(NPC_ID, QuestId.of("one_offer")));
            assertThatThrownBy(() -> offers.add(new DialogueQuestOffer(NPC_ID, QuestId.of("second_offer"))))
                    .isInstanceOf(UnsupportedOperationException.class);
        }
    }

    private void givenPlayerState(
            Map<QuestId, QuestStatus> questStatuses,
            List<Skill> skills,
            Map<EncounterId, EncounterStatus> encounterStatuses
    ) {
        when(statusService.allFor(PLAYER_ID)).thenReturn(new PlayerQuestStatuses(PLAYER_ID, questStatuses));
        when(skillService.snapshotsOf(PLAYER_ID)).thenAnswer(call ->
                skills.stream().map(Skill::snapshot).toList());
        when(encounterStatusService.allFor(PLAYER_ID)).thenReturn(new PlayerEncounterStatuses(PLAYER_ID, encounterStatuses));
    }

    private static Dialogue dialogue(String dialogueId, int priority, Map<String, DialogueNode> nodes) {
        return dialogue(dialogueId, priority, nodes, null);
    }

    private static Dialogue dialogue(
            String dialogueId,
            int priority,
            Map<String, DialogueNode> nodes,
            Condition condition
    ) {
        List<Condition> conditions =
                condition == null ? List.of() : List.of(condition);
        return new Dialogue(DialogueId.of(dialogueId), "start", nodes, conditions, priority);
    }

    private static DialogueNode node(DialogueChoice... choices) {
        return new DialogueNode("A test conversation node", List.of(choices));
    }

    private static DialogueChoice next(String text, String nextNode) {
        return new DialogueChoice(text, nextNode, null, null, null, List.of());
    }

    private static DialogueChoice nextWithAction(
            String text,
            String nextNode,
            DialogueAction action
    ) {
        return new DialogueChoice(text, nextNode, null, null, action, List.of());
    }

    private static DialogueChoice nextWithConditions(
            String text,
            String nextNode,
            Condition... conditions
    ) {
        return new DialogueChoice(text, nextNode, null, null, null, List.of(conditions));
    }

    private static DialogueChoice accept(QuestId questId) {
        return new DialogueChoice("Accept " + questId, null, questId, null,
                DialogueAction.ACCEPT_QUEST, List.of());
    }

    private static DialogueChoice choiceWithConditions(
            String text,
            QuestId questId,
            Condition... conditions
    ) {
        return new DialogueChoice(text, null, questId, null,
                DialogueAction.ACCEPT_QUEST, List.of(conditions));
    }
}
