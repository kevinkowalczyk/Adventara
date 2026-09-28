package de.htwsaar.stl.questplugin.dialogue.bukkit;

import de.htwsaar.stl.questplugin.dialogue.domain.config.DialogueAction;
import de.htwsaar.stl.questplugin.dialogue.domain.model.Dialogue;
import de.htwsaar.stl.questplugin.dialogue.domain.model.DialogueChoice;
import de.htwsaar.stl.questplugin.dialogue.domain.model.DialogueNode;
import de.htwsaar.stl.questplugin.dialogue.infrastructure.repository.DialogueRepository;
import de.htwsaar.stl.questplugin.lifecycle.QuestLifecycleService;
import de.htwsaar.stl.questplugin.npc.NpcRepository;
import de.htwsaar.stl.questplugin.npc.bukkit.menu.NpcQuestGuiController;
import org.bukkit.Bukkit;
import org.bukkit.Input;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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

    private DialogueSessionService sessions;

    @BeforeEach
    void setUp() {
        sessions = new DialogueSessionService(questLifecycleService, dialogueRepository, npcRepository, display, freezeManager, questMenu);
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
        DialogueChoice first = new DialogueChoice("Ask", null,null,  DialogueAction.CLOSE);
        DialogueChoice second = new DialogueChoice("Leave", null, null, DialogueAction.CLOSE);
        givenDialogueIsReady(first, second);
        when(freezeManager.freeze(player)).thenReturn(true);
        when(freezeManager.isFrozen(PLAYER_ID)).thenReturn(true);
        when(npcRepository.find(NPC_ID)).thenReturn(java.util.Optional.empty());

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer(PLAYER_ID)).thenReturn(player);
            bukkit.when(() ->  player.getCurrentInput()).thenReturn(heldInput);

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
        when(freezeManager.freeze(player)).thenReturn(true);
        when(freezeManager.isFrozen(PLAYER_ID)).thenReturn(true);
        when(npcRepository.find(NPC_ID)).thenReturn(java.util.Optional.empty());
        when(player.getCurrentInput()).thenReturn(heldInput);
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

    /** Provides one greeting node so tests can focus on session and selection behavior. */
    private void givenDialogueIsReady(DialogueChoice... choices) {
        Dialogue dialogue = new Dialogue("miner_intro", "greeting",
                Map.of("greeting", new DialogueNode("Hello", List.of(choices))));
        when(dialogueRepository.findByNpcId(NPC_ID)).thenReturn(List.of(dialogue));
    }
}
