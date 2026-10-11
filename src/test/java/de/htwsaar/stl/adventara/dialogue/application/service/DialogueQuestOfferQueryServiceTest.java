package de.htwsaar.stl.adventara.dialogue.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.htwsaar.stl.adventara.dialogue.application.model.DialogueQuestOffer;
import de.htwsaar.stl.adventara.dialogue.application.port.DialogueDefinitionSource;
import de.htwsaar.stl.adventara.dialogue.domain.model.Dialogue;
import de.htwsaar.stl.adventara.dialogue.domain.model.DialogueAction;
import de.htwsaar.stl.adventara.dialogue.domain.model.DialogueChoice;
import de.htwsaar.stl.adventara.dialogue.domain.model.DialogueNode;
import de.htwsaar.stl.adventara.dialogue.domain.model.condition.Condition;
import de.htwsaar.stl.adventara.dialogue.domain.model.condition.EncounterCondition;
import de.htwsaar.stl.adventara.dialogue.domain.model.condition.QuestCondition;
import de.htwsaar.stl.adventara.dialogue.domain.model.condition.SkillCondition;
import de.htwsaar.stl.adventara.dialogue.domain.service.DialogueService;
import de.htwsaar.stl.adventara.dialogue.infrastructure.service.DialogueServiceImpl;
import de.htwsaar.stl.adventara.encounters.domain.model.EncounterStatus;
import de.htwsaar.stl.adventara.encounters.application.port.inbound.EncounterStatusQuery;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestStatusQuery;
import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.application.port.inbound.SkillSnapshotQuery;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DialogueQuestOfferQueryServiceTest {

    private static final UUID PLAYER_ID = UUID.fromString("20c5d22b-2f4c-42fa-97db-e8dd2eb22152");
    private static final String NPC_ID = "farmer";

    @Mock private DialogueDefinitionSource dialogueRepository;
    @Mock private SkillSnapshotQuery skillService;
    @Mock private QuestStatusQuery statusService;
    @Mock private EncounterStatusQuery encounterStatusService;

    private DialogueService dialogueService;
    private DialogueQuestOfferQueryService offerQuery;

    @BeforeEach
    void setUp() {
        dialogueService = new DialogueServiceImpl(
                new de.htwsaar.stl.adventara.dialogue.infrastructure.adapter.PlayerProgressConditionSource(skillService, statusService, encounterStatusService));
        offerQuery = new DialogueQuestOfferQueryService(dialogueRepository, dialogueService);
    }

    @Test
    void findReachableOffers_ShouldUseSelectedDialogueAndTraverseVisibleActionFreeChoices() {
        // Arrange
        Dialogue fallback = dialogue("fallback", 0, Map.of(
                "start", node(accept("wrong_dialogue_quest"))));
        Dialogue selected = dialogue("selected", 10, Map.of(
                "start", node(
                        next("Ask what happened", "details"),
                        accept("direct_offer"),
                        nextWithAction("Open quests", "unreachable_after_action", DialogueAction.OPEN_QUESTS),
                        choiceWithConditions("Hidden offer", "hidden_offer",
                                new EncounterCondition("farm_attack", EncounterStatus.COMPLETED))),
                "details", node(
                        accept("branch_offer"),
                        next("Back", "start"),
                        next("Continue", "conclusion")),
                "conclusion", node(accept("branch_offer"), accept("final_offer")),
                "unreachable_after_action", node(accept("must_not_be_reached"))),
                new QuestCondition("supplies_quest", QuestStatus.COMPLETED));
        when(dialogueRepository.findByNpcId(NPC_ID)).thenReturn(List.of(fallback, selected));
        givenPlayerState(
                Map.of("supplies_quest", QuestStatus.COMPLETED),
                List.of(new Skill(4, 0, SkillType.COMBAT)),
                Map.of("farm_attack", EncounterStatus.FAILED));

        // Act
        List<DialogueQuestOffer> offers = offerQuery.findReachableOffers(PLAYER_ID, NPC_ID);

        // Assert
        assertThat(offers)
                .as("only distinct offers reachable in the selected conversation should be returned")
                .containsExactly(
                        new DialogueQuestOffer(NPC_ID, "direct_offer"),
                        new DialogueQuestOffer(NPC_ID, "branch_offer"),
                        new DialogueQuestOffer(NPC_ID, "final_offer"));
        verify(statusService).allFor(PLAYER_ID);
        verify(skillService).snapshotsOf(PLAYER_ID);
        verify(encounterStatusService).allFor(PLAYER_ID);
    }

    @Test
    void findReachableOffers_ShouldIncludeOnlyChoicesWhoseQuestSkillAndEncounterConditionsPass() {
        // Arrange
        Dialogue dialogue = dialogue("offers", 0, Map.of(
                "start", node(
                        choiceWithConditions("Eligible", "eligible",
                                new QuestCondition("earlier", QuestStatus.COMPLETED),
                                new SkillCondition(SkillType.MINING, 3),
                                new EncounterCondition("mine_attack", EncounterStatus.FAILED)),
                        choiceWithConditions("Wrong quest state", "wrong_quest",
                                new QuestCondition("earlier", QuestStatus.ACTIVE)),
                        choiceWithConditions("Insufficient skill", "low_level",
                                new SkillCondition(SkillType.MINING, 4)),
                        choiceWithConditions("Wrong encounter result", "wrong_encounter",
                                new EncounterCondition("mine_attack", EncounterStatus.COMPLETED)))));
        when(dialogueRepository.findByNpcId(NPC_ID)).thenReturn(List.of(dialogue));
        givenPlayerState(
                Map.of("earlier", QuestStatus.COMPLETED),
                List.of(new Skill(3, 0, SkillType.MINING)),
                Map.of("mine_attack", EncounterStatus.FAILED));

        // Act
        List<DialogueQuestOffer> offers = offerQuery.findReachableOffers(PLAYER_ID, NPC_ID);

        // Assert
        assertThat(offers).containsExactly(new DialogueQuestOffer(NPC_ID, "eligible"));
    }

    @Test
    void findReachableOffers_ShouldNotTraverseHiddenOrDisconnectedNodes() {
        // Arrange
        Dialogue dialogue = dialogue("offers", 0, Map.of(
                "start", node(
                        nextWithConditions("Quest locked", "quest_branch",
                                new QuestCondition("earlier", QuestStatus.COMPLETED)),
                        nextWithConditions("Skill too low", "skill_branch",
                                new SkillCondition(SkillType.MINING, 3)),
                        nextWithConditions("Encounter not finished", "encounter_branch",
                                new EncounterCondition("mine_attack", EncounterStatus.COMPLETED))),
                "quest_branch", node(accept("quest_locked_offer")),
                "skill_branch", node(accept("skill_locked_offer")),
                "encounter_branch", node(accept("encounter_locked_offer")),
                "disconnected", node(accept("disconnected_offer"))));
        when(dialogueRepository.findByNpcId(NPC_ID)).thenReturn(List.of(dialogue));
        givenPlayerState(
                Map.of("earlier", QuestStatus.LOCKED),
                List.of(new Skill(2, 0, SkillType.MINING)),
                Map.of("mine_attack", EncounterStatus.FAILED));

        // Act
        List<DialogueQuestOffer> offers = offerQuery.findReachableOffers(PLAYER_ID, NPC_ID);

        // Assert
        assertThat(offers)
                .as("conditions on navigation choices and disconnected nodes must hide their offers")
                .isEmpty();
    }

    @Test
    void findReachableOffers_ShouldReturnNpcSpecificOffersWhenDialogueIsShared() {
        // Arrange
        Dialogue sharedDialogue = dialogue("shared", 0, Map.of(
                "start", node(accept("shared_quest"))));
        when(dialogueRepository.findByNpcId("farmer")).thenReturn(List.of(sharedDialogue));
        when(dialogueRepository.findByNpcId("miner")).thenReturn(List.of(sharedDialogue));
        givenPlayerState(Map.of(), List.of(), Map.of());

        // Act
        List<DialogueQuestOffer> farmerOffers = offerQuery.findReachableOffers(PLAYER_ID, "farmer");
        List<DialogueQuestOffer> minerOffers = offerQuery.findReachableOffers(PLAYER_ID, "miner");

        // Assert
        assertThat(farmerOffers).containsExactly(new DialogueQuestOffer("farmer", "shared_quest"));
        assertThat(minerOffers).containsExactly(new DialogueQuestOffer("miner", "shared_quest"));
    }

    @Test
    void findReachableOffers_ShouldReturnEmptyWhenNoDialogueIsAvailable() {
        // Arrange
        Dialogue restricted = dialogue("restricted", 1, Map.of(
                "start", node(accept("unavailable_quest"))),
                new QuestCondition("prerequisite", QuestStatus.COMPLETED));
        when(dialogueRepository.findByNpcId(NPC_ID)).thenReturn(List.of(restricted));
        givenPlayerState(Map.of(), List.of(), Map.of());

        // Act
        List<DialogueQuestOffer> offers = offerQuery.findReachableOffers(PLAYER_ID, NPC_ID);

        // Assert
        assertThat(offers).isEmpty();
    }

    @Test
    void findReachableOffers_ShouldNotFallBackToLowerPriorityDialogueWhenSelectedHasNoOffer() {
        // Arrange
        Dialogue selected = dialogue("selected", 10, Map.of(
                "start", node(new DialogueChoice(
                        "Goodbye", null, null, null, DialogueAction.CLOSE, List.of()))));
        Dialogue lowerPriority = dialogue("lower_priority", 0, Map.of(
                "start", node(accept("unselected_offer"))));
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
    void findReachableOffers_ShouldReturnEmptyWithoutCapturingPlayerStateWhenNpcHasNoDialogues() {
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
    void findReachableOffers_ShouldReturnAnImmutableResult() {
        // Arrange
        Dialogue dialogue = dialogue("offers", 0, Map.of(
                "start", node(accept("one_offer"))));
        when(dialogueRepository.findByNpcId(NPC_ID)).thenReturn(List.of(dialogue));
        givenPlayerState(Map.of(), List.of(), Map.of());

        // Act
        List<DialogueQuestOffer> offers = offerQuery.findReachableOffers(PLAYER_ID, NPC_ID);

        // Assert
        assertThat(offers).containsExactly(new DialogueQuestOffer(NPC_ID, "one_offer"));
        assertThatThrownBy(() -> offers.add(new DialogueQuestOffer(NPC_ID, "second_offer")))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    private void givenPlayerState(
            Map<String, QuestStatus> questStatuses,
            List<Skill> skills,
            Map<String, EncounterStatus> encounterStatuses
    ) {
        when(statusService.allFor(PLAYER_ID)).thenReturn(questStatuses);
        when(skillService.snapshotsOf(PLAYER_ID)).thenAnswer(call ->
                skills.stream().map(Skill::snapshot).toList());
        when(encounterStatusService.allFor(PLAYER_ID)).thenReturn(encounterStatuses);
    }

    private static Dialogue dialogue(String id, int priority, Map<String, DialogueNode> nodes) {
        return dialogue(id, priority, nodes, null);
    }

    private static Dialogue dialogue(
            String id,
            int priority,
            Map<String, DialogueNode> nodes,
            Condition condition
    ) {
        List<Condition> conditions =
                condition == null ? List.of() : List.of(condition);
        return new Dialogue(id, "start", nodes, conditions, priority);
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

    private static DialogueChoice accept(String questId) {
        return new DialogueChoice("Accept " + questId, null, questId, null,
                DialogueAction.ACCEPT_QUEST, List.of());
    }

    private static DialogueChoice choiceWithConditions(
            String text,
            String questId,
            Condition... conditions
    ) {
        return new DialogueChoice(text, null, questId, null,
                DialogueAction.ACCEPT_QUEST, List.of(conditions));
    }
}
