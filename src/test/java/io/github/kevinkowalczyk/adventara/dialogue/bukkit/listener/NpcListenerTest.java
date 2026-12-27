package io.github.kevinkowalczyk.adventara.dialogue.bukkit.listener;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.dialogue.application.port.inbound.DialogueConversationUseCase;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.inbound.DialogueSessionQuery;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound.NpcQuestMenuPort;
import io.github.kevinkowalczyk.adventara.npc.application.port.inbound.NpcCatalogQuery;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestProgressRecorder;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.NpcTalkTarget;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Input;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mockito;

/** Retains the two click branches blocked by MockBukkit's PlayerMock#getCurrentInput(). */
class NpcListenerTest {
    private final UUID playerId = UUID.randomUUID();
    private final NpcQuestMenuPort menus = mock(NpcQuestMenuPort.class);
    private final NpcCatalogQuery catalog = mock(NpcCatalogQuery.class);
    private final DialogueConversationUseCase conversations = mock(DialogueConversationUseCase.class);
    private final DialogueSessionQuery sessions = mock(DialogueSessionQuery.class);
    private final QuestProgressRecorder progressRecorder = mock(QuestProgressRecorder.class);
    private final PlayerInteractEntityEvent event = mock(PlayerInteractEntityEvent.class);
    private final PersistentDataContainer data = mock(PersistentDataContainer.class);
    private NpcListener listener;

    @BeforeEach
    void setUp() {
        JavaPlugin plugin = mock(JavaPlugin.class);
        Mockito.doReturn("adventara").when(plugin).namespace();
        listener = new NpcListener(plugin, menus, catalog, conversations, sessions, progressRecorder);
        Entity clicked = mock(Entity.class);
        Player player = mock(Player.class);
        Input input = mock(Input.class);
        when(event.getRightClicked()).thenReturn(clicked);
        when(clicked.getPersistentDataContainer()).thenReturn(data);
        when(event.getPlayer()).thenReturn(player);
        when(player.getUniqueId()).thenReturn(playerId);
        when(player.getCurrentInput()).thenReturn(input);
        when(event.getHand()).thenReturn(EquipmentSlot.HAND);
        when(progressRecorder.captureNpcTalkTargets(any(), any())).thenReturn(List.of());
    }

    private void givenNpc(String displayName) {
        when(data.get(any(NamespacedKey.class), any(PersistentDataType.class))).thenReturn("miner");
        NpcDefinition definition = new NpcDefinition(
                NpcId.of("miner"), displayName, null, "world", 0, 64, 0, 0);
        when(catalog.find(NpcId.of("miner"))).thenReturn(Optional.of(definition));
        when(catalog.displayNameOf(NpcId.of("miner"))).thenReturn(displayName);
    }

    @Test
    void clickDoesNotOpenTheMenuWhenADialogueStarted() {
        // Arrange
        givenNpc("Miner");
        when(conversations.start(any(), any(), any())).thenReturn(true);

        // Act
        listener.onNpcClick(event);

        // Assert
        verify(menus, never()).open(any(), any(), any());
    }

    @Test
    void clickOpensTheMenuWithTheDisplayNameWhenNoDialogueApplies() {
        // Arrange
        givenNpc("Miner");
        when(conversations.start(any(), any(), any())).thenReturn(false);

        // Act
        listener.onNpcClick(event);

        // Assert
        verify(menus).open(playerId, NpcId.of("miner"), "Miner");
    }

    @Test
    void capturesBeforeStartingDialogueAndRecordsOnlyWhenDialogueOpened() {
        // Arrange
        givenNpc("Miner");
        NpcId miner = NpcId.of("miner");
        List<NpcTalkTarget> captured = List.of(new NpcTalkTarget(QuestId.of("warn"), ObjectiveKey.of("warn_bram")));
        when(progressRecorder.captureNpcTalkTargets(playerId, miner)).thenReturn(captured);
        when(sessions.isActive(playerId)).thenReturn(false, true);
        when(conversations.start(any(), any(), any())).thenReturn(true);

        // Act
        listener.onNpcClick(event);

        // Assert
        InOrder order = Mockito.inOrder(progressRecorder, conversations);
        order.verify(progressRecorder).captureNpcTalkTargets(playerId, miner);
        order.verify(conversations).start(any(), any(), any());
        order.verify(progressRecorder).onNpcTalk(playerId, miner, captured);
    }

    @Test
    void doesNotRecordWhenDialogueStartWasRefusedOrUnavailable() {
        // Arrange
        givenNpc("Miner");
        NpcId miner = NpcId.of("miner");
        List<NpcTalkTarget> captured = List.of(new NpcTalkTarget(QuestId.of("warn"), ObjectiveKey.of("warn_bram")));
        when(progressRecorder.captureNpcTalkTargets(playerId, miner)).thenReturn(captured);
        when(sessions.isActive(playerId)).thenReturn(false, false);
        when(conversations.start(any(), any(), any())).thenReturn(true);

        // Act
        listener.onNpcClick(event);

        // Assert
        verify(progressRecorder, never()).onNpcTalk(any(), any(), any());
    }

    @Test
    void capturesBeforeOpeningFallbackQuestMenuAndRecordsCapturedTargets() {
        // Arrange
        givenNpc("Miner");
        NpcId miner = NpcId.of("miner");
        List<NpcTalkTarget> captured = List.of(new NpcTalkTarget(QuestId.of("warn"), ObjectiveKey.of("warn_bram")));
        when(progressRecorder.captureNpcTalkTargets(playerId, miner)).thenReturn(captured);
        when(conversations.start(any(), any(), any())).thenReturn(false);

        // Act
        listener.onNpcClick(event);

        // Assert
        InOrder order = Mockito.inOrder(progressRecorder, menus);
        order.verify(progressRecorder).captureNpcTalkTargets(playerId, miner);
        order.verify(menus).open(playerId, miner, "Miner");
        order.verify(progressRecorder).onNpcTalk(playerId, miner, captured);
    }

    @Test
    void skipsRecordingWhenNoTalkTargetsWereActiveBeforeInteraction() {
        // Arrange
        givenNpc("Miner");
        when(sessions.isActive(playerId)).thenReturn(false, true);
        when(conversations.start(any(), any(), any())).thenReturn(true);

        // Act
        listener.onNpcClick(event);

        // Assert
        verify(progressRecorder, never()).onNpcTalk(any(), any(), any());
    }
}
