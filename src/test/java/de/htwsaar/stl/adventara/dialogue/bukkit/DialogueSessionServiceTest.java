package de.htwsaar.stl.adventara.dialogue.bukkit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.mock;
import de.htwsaar.stl.adventara.dialogue.domain.model.Dialogue;
import de.htwsaar.stl.adventara.dialogue.domain.model.DialogueChoice;
import de.htwsaar.stl.adventara.dialogue.domain.model.DialogueNode;
import de.htwsaar.stl.adventara.dialogue.domain.service.DialogueService;
import de.htwsaar.stl.adventara.dialogue.domain.model.DialogueAction;
import de.htwsaar.stl.adventara.dialogue.infrastructure.repository.DialogueRepository;
import de.htwsaar.stl.adventara.encounters.application.port.EncounterStartFeedback;
import de.htwsaar.stl.adventara.encounters.application.port.inbound.EncounterService;
import de.htwsaar.stl.adventara.encounters.domain.events.EncounterStartRequestedEvent;
import de.htwsaar.stl.adventara.encounters.domain.service.EncounterStartResult;
import de.htwsaar.stl.adventara.encounters.infrastructure.listener.EncounterStartListener;
import de.htwsaar.stl.adventara.npc.bukkit.menu.NpcQuestGuiController;
import de.htwsaar.stl.adventara.npc.domain.repository.NpcRepository;
import de.htwsaar.stl.adventara.quest.domain.lifecycle.QuestLifecycleService;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import de.htwsaar.stl.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Bukkit;
import org.bukkit.Input;
import org.bukkit.entity.Player;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DialogueSessionServiceTest {

    private static final String NPC_ID = "miner";
    private static final UUID PLAYER_ID = UUID.randomUUID();

    @Mock private DialogueRepository dialogueRepository;
    @Mock private NpcRepository npcRepository;
    @Mock private PlayerDialogue display;
    @Mock private DialogueFreezeManager freezeManager;
    @Mock private NpcQuestGuiController questMenu;
    @Mock private Player player;
    @Mock private Input heldInput;
    @Mock private QuestLifecycleService questLifecycleService;
    @Mock private DialogueService dialogueService;
    @Mock private DomainEventPublisher eventPublisher;
    @Mock private EncounterService encounters;
    @Mock private EncounterStartFeedback feedback;

    private final EventBus encounterEvents = new EventBus();
    private EncounterStartListener encounterListener;

    private DialogueSessionService sessions;

    @BeforeEach
    void setUp() {
        sessions = new DialogueSessionService(questLifecycleService, dialogueRepository, npcRepository,
                display, freezeManager, questMenu, dialogueService, eventPublisher);
        encounterListener = new EncounterStartListener(mock(DomainEventSubscriptions.class), encounters, feedback);
        encounterEvents.register(encounterListener);
    }

    @AfterEach
    void tearDown() {
        encounterEvents.unregister(encounterListener);
    }

    @Test
    void startWithoutDialogueLeavesPlayerFree() {
        // Arrange
        when(dialogueRepository.findByNpcId(NPC_ID)).thenReturn(List.of());

        // Act
        boolean started = sessions.start(PLAYER_ID, NPC_ID);

        // Assert
        assertThat(started)
                .as("NPCs without dialogue should retain the quest menu fallback")
                .isFalse();

        verify(freezeManager, never()).freeze(any());
    }

    @Test
    void navigationWrapsAroundChoicesAndReleasesSeatOnEnd() {
        // Arrange
        DialogueChoice first = new DialogueChoice("Ask", null, null, DialogueAction.CLOSE);
        DialogueChoice second = new DialogueChoice("Leave", null, null, DialogueAction.CLOSE);
        givenDialogueIsReady(first, second);
        givenPlayerCanStartDialogue();
        givenAllChoicesAvailable();
        when(freezeManager.isFrozen(PLAYER_ID)).thenReturn(true);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer(PLAYER_ID)).thenReturn(player);

            // Act
            boolean started = sessions.start(PLAYER_ID, NPC_ID);
            sessions.navigate(PLAYER_ID, -1);
            sessions.navigate(PLAYER_ID, 1);
            sessions.endCurrent(PLAYER_ID);

            // Assert
            assertThat(started)
                    .as("a configured dialogue should start after mounting succeeds")
                    .isTrue();

            assertThat(sessions.isActive(PLAYER_ID))
                    .as("ending the dialogue should remove its session")
                    .isFalse();

            verify(display).showNode(org.mockito.ArgumentMatchers.eq(PLAYER_ID),
                    org.mockito.ArgumentMatchers.eq(NPC_ID), any(), org.mockito.ArgumentMatchers.eq(1));

            verify(display, org.mockito.Mockito.times(2)).showNode(org.mockito.ArgumentMatchers.eq(PLAYER_ID),
                    org.mockito.ArgumentMatchers.eq(NPC_ID), any(), org.mockito.ArgumentMatchers.eq(0));

            verify(freezeManager).unfreeze(PLAYER_ID);
        }
    }

    @Test
    void failedMountDoesNotCreateSession() {
        // Arrange
        givenDialogueIsReady(new DialogueChoice("Leave", null, null, DialogueAction.CLOSE));
        givenAllChoicesAvailable();
        when(freezeManager.freeze(player)).thenReturn(false);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer(PLAYER_ID)).thenReturn(player);

            // Act
            boolean handled = sessions.start(PLAYER_ID, NPC_ID);

            // Assert
            assertThat(handled)
                    .as("mount failure should not open the NPC quest menu")
                    .isTrue();

            assertThat(sessions.isActive(PLAYER_ID))
                    .as("mount failure should leave no active dialogue")
                    .isFalse();

            verify(display, never()).showNode(any(), any(), any(), org.mockito.ArgumentMatchers.anyInt());
        }
    }

    @Test
    void movementHeldBeforeNpcClickDoesNotNavigateUntilReleasedAndPressedAgain() {
        // Arrange
        DialogueChoice first = new DialogueChoice("Ask", null, null, DialogueAction.CLOSE);
        DialogueChoice second = new DialogueChoice("Leave", null, null, DialogueAction.CLOSE);
        givenDialogueIsReady(first, second);
        givenPlayerCanStartDialogue();
        givenAllChoicesAvailable();
        when(freezeManager.isFrozen(PLAYER_ID)).thenReturn(true);
        when(heldInput.isForward()).thenReturn(true);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer(PLAYER_ID)).thenReturn(player);

            // Act
            sessions.start(PLAYER_ID, NPC_ID);
            sessions.handleInput(PLAYER_ID, true, false, false, false);

            // Assert
            verify(display, times(1)).showNode(org.mockito.ArgumentMatchers.eq(PLAYER_ID),
                    org.mockito.ArgumentMatchers.eq(NPC_ID), any(), org.mockito.ArgumentMatchers.eq(0));
            verify(display, never()).showNode(org.mockito.ArgumentMatchers.eq(PLAYER_ID),
                    org.mockito.ArgumentMatchers.eq(NPC_ID), any(), org.mockito.ArgumentMatchers.eq(1));

            // Act
            sessions.handleInput(PLAYER_ID, false, false, false, false);
            sessions.handleInput(PLAYER_ID, true, false, false, false);

            // Assert
            verify(display).showNode(org.mockito.ArgumentMatchers.eq(PLAYER_ID),
                    org.mockito.ArgumentMatchers.eq(NPC_ID), any(), org.mockito.ArgumentMatchers.eq(1));
        }
    }

    @Test
    void filteredChoices_ShouldUseVisibleIndexForDisplayAndConfirmation() {
        // Arrange
        DialogueChoice hidden = new DialogueChoice("Hidden", null, "hidden_quest", DialogueAction.ACCEPT_QUEST);
        DialogueChoice visible = new DialogueChoice("Accept", null, "visible_quest", DialogueAction.ACCEPT_QUEST);
        givenDialogueIsReady(hidden, visible);
        givenPlayerCanStartDialogue();
        when(freezeManager.isFrozen(PLAYER_ID)).thenReturn(true);
        when(dialogueService.getPlayerChoices(eq(PLAYER_ID), any(DialogueNode.class)))
                .thenReturn(List.of(visible));

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer(PLAYER_ID)).thenReturn(player);

            // Act
            sessions.start(PLAYER_ID, NPC_ID);
            sessions.handleInput(PLAYER_ID, false, false, true, false);

            // Assert
            ArgumentCaptor<DialogueNode> displayedNode = ArgumentCaptor.forClass(DialogueNode.class);
            verify(display).showNode(eq(PLAYER_ID), eq(NPC_ID), displayedNode.capture(), eq(0));
            assertThat(displayedNode.getValue().choices())
                    .as("only eligible choices should be displayed")
                    .containsExactly(visible);
            verify(questLifecycleService).acceptQuestFromDialogue(PLAYER_ID, "visible_quest");
            verify(questLifecycleService, never()).acceptQuestFromDialogue(PLAYER_ID, "hidden_quest");
        }
    }

    @Test
    void noVisibleChoices_ShouldAllowJumpToEndConversation() {
        // Arrange
        givenDialogueIsReady(new DialogueChoice("Hidden", null, null, DialogueAction.CLOSE));
        givenPlayerCanStartDialogue();
        when(freezeManager.isFrozen(PLAYER_ID)).thenReturn(true);
        when(dialogueService.getPlayerChoices(eq(PLAYER_ID), any(DialogueNode.class)))
                .thenReturn(List.of());

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer(PLAYER_ID)).thenReturn(player);

            // Act
            sessions.start(PLAYER_ID, NPC_ID);
            sessions.handleInput(PLAYER_ID, false, false, true, false);

            // Assert
            ArgumentCaptor<DialogueNode> displayedNode = ArgumentCaptor.forClass(DialogueNode.class);
            verify(display).showNode(eq(PLAYER_ID), eq(NPC_ID), displayedNode.capture(), eq(0));
            assertThat(displayedNode.getValue().choices())
                    .as("a node without eligible choices should display no options")
                    .isEmpty();
            assertThat(sessions.isActive(PLAYER_ID))
                    .as("jump should end a conversation with no available choices")
                    .isFalse();
            verify(freezeManager).unfreeze(PLAYER_ID);
        }
    }

    @Test
    void choiceBecomesUnavailable_ShouldRefreshWithoutExecutingIt() {
        // Arrange
        DialogueChoice offer = new DialogueChoice("Accept", null, "quest", DialogueAction.ACCEPT_QUEST);
        givenDialogueIsReady(offer);
        givenPlayerCanStartDialogue();
        when(freezeManager.isFrozen(PLAYER_ID)).thenReturn(true);
        when(dialogueService.getPlayerChoices(eq(PLAYER_ID), any(DialogueNode.class)))
                .thenReturn(List.of(offer), List.of());

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer(PLAYER_ID)).thenReturn(player);

            // Act
            sessions.start(PLAYER_ID, NPC_ID);
            sessions.handleInput(PLAYER_ID, false, false, true, false);

            // Assert
            assertThat(sessions.isActive(PLAYER_ID))
                    .as("the conversation should remain open after a stale choice is rejected")
                    .isTrue();
            verify(questLifecycleService, never()).acceptQuestFromDialogue(any(), any());
            ArgumentCaptor<DialogueNode> displayedNodes = ArgumentCaptor.forClass(DialogueNode.class);
            verify(display, times(2)).showNode(eq(PLAYER_ID), eq(NPC_ID), displayedNodes.capture(), eq(0));
            assertThat(displayedNodes.getAllValues().getLast().choices())
                    .as("the refreshed node should no longer show the stale choice")
                    .isEmpty();
        }
    }

    @Test
    void nextNode_ShouldFilterItsChoicesBeforeDisplayingIt() {
        // Arrange
        DialogueChoice continueChoice = new DialogueChoice("Continue", "followup", null, null);
        DialogueChoice hidden = new DialogueChoice("Hidden", null, null, DialogueAction.CLOSE);
        DialogueChoice visible = new DialogueChoice("Visible", null, null, DialogueAction.CLOSE);
        Dialogue dialogue = new Dialogue("miner_intro", "greeting", Map.of(
                "greeting", new DialogueNode("Hello", List.of(continueChoice)),
                "followup", new DialogueNode("Next", List.of(hidden, visible))));
        when(dialogueRepository.findByNpcId(NPC_ID)).thenReturn(List.of(dialogue));
        when(dialogueService.getPlayerDialogue(PLAYER_ID, List.of(dialogue)))
                .thenReturn(Optional.of(dialogue));
        givenPlayerCanStartDialogue();
        when(freezeManager.isFrozen(PLAYER_ID)).thenReturn(true);
        when(dialogueService.getPlayerChoices(eq(PLAYER_ID), any(DialogueNode.class)))
                .thenAnswer(invocation -> {
                    DialogueNode node = invocation.getArgument(1, DialogueNode.class);
                    return "Next".equals(node.text()) ? List.of(visible) : node.choices();
                });

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer(PLAYER_ID)).thenReturn(player);

            // Act
            sessions.start(PLAYER_ID, NPC_ID);
            sessions.handleInput(PLAYER_ID, false, false, true, false);

            // Assert
            ArgumentCaptor<DialogueNode> displayedNodes = ArgumentCaptor.forClass(DialogueNode.class);
            verify(display, times(2)).showNode(eq(PLAYER_ID), eq(NPC_ID), displayedNodes.capture(), eq(0));
            assertThat(displayedNodes.getAllValues().getLast().choices())
                    .as("the next node should contain only its eligible choice")
                    .containsExactly(visible);
            assertThat(sessions.isActive(PLAYER_ID))
                    .as("moving to the next node should keep the conversation active")
                    .isTrue();
        }
    }

    @Test
    void encounterConfirmation_ShouldStartOnceAfterReleasingThePlayer() {
        // Arrange
        when(encounters.start(PLAYER_ID, NPC_ID, "farmer_rescue"))
                .thenReturn(CompletableFuture.completedStage(EncounterStartResult.STARTED));
        doAnswer(invocation -> {
            encounterEvents.post(invocation.getArgument(0));
            return null;
        }).when(eventPublisher).publish(any());
        DialogueChoice accept = new DialogueChoice("Help", null, null, "farmer_rescue",
                DialogueAction.START_ENCOUNTER, List.of());
        givenDialogueIsReady(accept);
        givenPlayerCanStartDialogue();
        givenAllChoicesAvailable();
        when(freezeManager.isFrozen(PLAYER_ID)).thenReturn(true);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer(PLAYER_ID)).thenReturn(player);

            // Act
            sessions.start(PLAYER_ID, NPC_ID);

            // Assert
            verifyNoInteractions(eventPublisher);

            // Act
            sessions.handleInput(PLAYER_ID, false, false, true, false);
            sessions.handleInput(PLAYER_ID, false, false, true, false);

            // Assert
            var order = inOrder(freezeManager, eventPublisher);
            order.verify(freezeManager).unfreeze(PLAYER_ID);
            order.verify(eventPublisher).publish(new EncounterStartRequestedEvent(
                    PLAYER_ID, NPC_ID, "farmer_rescue"));
            verify(eventPublisher, times(1)).publish(any());
            verify(encounters).start(PLAYER_ID, NPC_ID, "farmer_rescue");
            verify(feedback).send(PLAYER_ID, EncounterStartResult.STARTED);
            verifyNoInteractions(questLifecycleService);
            assertThat(sessions.isActive(PLAYER_ID)).isFalse();
        }
    }

    @Test
    void declinedEncounter_ShouldCloseWithoutPublishingARequest() {
        // Arrange
        givenDialogueIsReady(new DialogueChoice("Not now", null, null, DialogueAction.CLOSE));
        givenPlayerCanStartDialogue();
        givenAllChoicesAvailable();
        when(freezeManager.isFrozen(PLAYER_ID)).thenReturn(true);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer(PLAYER_ID)).thenReturn(player);

            // Act
            sessions.start(PLAYER_ID, NPC_ID);
            sessions.handleInput(PLAYER_ID, false, false, true, false);

            // Assert
            verifyNoInteractions(eventPublisher, questLifecycleService, encounters, feedback);
            assertThat(sessions.isActive(PLAYER_ID)).isFalse();
        }
    }

    /** Provides one greeting node so tests can focus on session and selection behavior. */
    private void givenDialogueIsReady(DialogueChoice... choices) {
        Dialogue dialogue = new Dialogue("miner_intro", "greeting",
                Map.of("greeting", new DialogueNode("Hello", List.of(choices))));
        when(dialogueRepository.findByNpcId(NPC_ID)).thenReturn(List.of(dialogue));
        when(dialogueService.getPlayerDialogue(PLAYER_ID, List.of(dialogue)))
                .thenReturn(Optional.of(dialogue));
    }

    /** Mounts an online player with an initial input snapshot for a dialogue session. */
    private void givenPlayerCanStartDialogue() {
        when(freezeManager.freeze(player)).thenReturn(true);
        when(npcRepository.find(NPC_ID)).thenReturn(Optional.empty());
        when(player.getCurrentInput()).thenReturn(heldInput);
    }

    /** Preserves every configured choice when exercising movement behavior. */
    private void givenAllChoicesAvailable() {
        when(dialogueService.getPlayerChoices(eq(PLAYER_ID), any(DialogueNode.class)))
                .thenAnswer(invocation -> invocation.getArgument(1, DialogueNode.class).choices());
    }
}
