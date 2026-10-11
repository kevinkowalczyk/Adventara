package de.htwsaar.stl.adventara.npc.bukkit.listener;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.htwsaar.stl.adventara.dialogue.application.port.inbound.DialogueConversationUseCase;
import de.htwsaar.stl.adventara.dialogue.application.port.inbound.DialogueSessionQuery;
import de.htwsaar.stl.adventara.npc.bukkit.menu.NpcQuestGuiController;
import de.htwsaar.stl.adventara.npc.domain.model.NpcDefinition;
import de.htwsaar.stl.adventara.npc.application.port.inbound.NpcCatalogQuery;
import java.util.Optional;
import java.util.UUID;
import net.kyori.adventure.text.Component;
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

class NpcListenerTest {
    private final UUID playerId = UUID.randomUUID();
    private final NpcQuestGuiController controller = mock(NpcQuestGuiController.class);
    private final NpcCatalogQuery npcs = mock(NpcCatalogQuery.class);
    private final DialogueConversationUseCase conversations = mock(DialogueConversationUseCase.class);
    private final DialogueSessionQuery sessions = mock(DialogueSessionQuery.class);
    private final PlayerInteractEntityEvent event = mock(PlayerInteractEntityEvent.class);
    private final PersistentDataContainer data = mock(PersistentDataContainer.class);
    private NpcListener listener;

    @BeforeEach
    void setUp() {
        JavaPlugin plugin = mock(JavaPlugin.class);
        org.mockito.Mockito.doReturn("adventara").when(plugin).namespace();
        listener = new NpcListener(plugin, controller, npcs, conversations, sessions);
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
                "miner", displayName, null, "world", 0, 64, 0, 0);
        when(npcs.find("miner")).thenReturn(Optional.of(definition));
        when(npcs.displayNameOf("miner")).thenReturn(displayName);
    }

    @Test
    void click_ShouldIgnoreEntitiesWithoutNpcMarker() {
        listener.onNpcClick(event);

        verify(event, never()).setCancelled(true);
        verify(controller, never()).openMenu(any(), any(), any());
    }

    @Test
    void click_ShouldLeaveMarkedEntitiesWithoutDefinitionUntouched() {
        when(data.get(any(NamespacedKey.class), any(PersistentDataType.class))).thenReturn("gone");
        when(npcs.find("gone")).thenReturn(Optional.empty());

        listener.onNpcClick(event);

        verify(event, never()).setCancelled(true);
    }

    @Test
    void click_ShouldOnlyCancelWhileADialogueRuns() {
        givenNpc("Miner");
        when(sessions.isActive(playerId)).thenReturn(true);

        listener.onNpcClick(event);

        verify(event).setCancelled(true);
        verify(conversations, never()).start(any(), any(), any());
        verify(controller, never()).openMenu(any(), any(), any());
    }

    @Test
    void click_ShouldOnlyCancelForTheOffHand() {
        givenNpc("Miner");
        when(event.getHand()).thenReturn(EquipmentSlot.OFF_HAND);

        listener.onNpcClick(event);

        verify(event).setCancelled(true);
        verify(conversations, never()).start(any(), any(), any());
    }

    @Test
    void click_ShouldNotOpenTheMenuWhenADialogueStarted() {
        givenNpc("Miner");
        when(conversations.start(any(), any(), any())).thenReturn(true);

        listener.onNpcClick(event);

        verify(controller, never()).openMenu(any(), any(), any());
    }

    @Test
    void click_ShouldOpenTheMenuWithTheDisplayNameWhenNoDialogueApplies() {
        givenNpc("Miner");
        when(conversations.start(any(), any(), any())).thenReturn(false);

        listener.onNpcClick(event);

        verify(controller).openMenu(playerId, "miner", Component.text("Miner Menu"));
    }
}
