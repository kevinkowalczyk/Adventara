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

/** Retains the two click branches blocked by MockBukkit's PlayerMock#getCurrentInput(). */
class NpcListenerTest {
    private final UUID playerId = UUID.randomUUID();
    private final NpcQuestMenuPort menus = mock(NpcQuestMenuPort.class);
    private final NpcCatalogQuery catalog = mock(NpcCatalogQuery.class);
    private final DialogueConversationUseCase conversations = mock(DialogueConversationUseCase.class);
    private final DialogueSessionQuery sessions = mock(DialogueSessionQuery.class);
    private final PlayerInteractEntityEvent event = mock(PlayerInteractEntityEvent.class);
    private final PersistentDataContainer data = mock(PersistentDataContainer.class);
    private NpcListener listener;

    @BeforeEach
    void setUp() {
        JavaPlugin plugin = mock(JavaPlugin.class);
        org.mockito.Mockito.doReturn("adventara").when(plugin).namespace();
        listener = new NpcListener(plugin, menus, catalog, conversations, sessions);
        Entity clicked = mock(Entity.class);
        Player player = mock(Player.class);
        Input input = mock(Input.class);
        when(event.getRightClicked()).thenReturn(clicked);
        when(clicked.getPersistentDataContainer()).thenReturn(data);
        when(event.getPlayer()).thenReturn(player);
        when(player.getUniqueId()).thenReturn(playerId);
        when(player.getCurrentInput()).thenReturn(input);
        when(event.getHand()).thenReturn(EquipmentSlot.HAND);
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
}
