package de.htwsaar.stl.adventara.npc.bukkit.listener;

import de.htwsaar.stl.adventara.npc.bukkit.NpcKeys;
import de.htwsaar.stl.adventara.dialogue.application.port.inbound.DialogueConversationUseCase;
import de.htwsaar.stl.adventara.dialogue.application.port.inbound.DialogueSessionQuery;
import de.htwsaar.stl.adventara.dialogue.domain.session.DialogueInput;
import de.htwsaar.stl.adventara.npc.bukkit.menu.NpcQuestGuiController;
import de.htwsaar.stl.adventara.npc.application.port.inbound.NpcCatalogQuery;
import net.kyori.adventure.text.Component;
import org.bukkit.Input;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

@org.springframework.stereotype.Component
public class NpcListener implements Listener {

    private final NpcQuestGuiController controller;
    private final NpcCatalogQuery npcCatalog;
    private final DialogueConversationUseCase conversations;
    private final DialogueSessionQuery dialogueSessions;
    private final NamespacedKey npcIdKey;

    public NpcListener(
            JavaPlugin plugin,
            NpcQuestGuiController controller,
            NpcCatalogQuery npcCatalog,
            DialogueConversationUseCase conversations,
            DialogueSessionQuery dialogueSessions
    ) {
        this.controller = controller;
        this.npcCatalog = npcCatalog;
        this.conversations = conversations;
        this.dialogueSessions = dialogueSessions;
        this.npcIdKey = NpcKeys.npcId(plugin);
    }

    @EventHandler
    public void onNpcClick(PlayerInteractEntityEvent event) {
        Entity clicked = event.getRightClicked();

        String npcId = clicked.getPersistentDataContainer()
                .get(npcIdKey, PersistentDataType.STRING);

        if (npcId == null) {
            return; // no Quest-NPC, normal Villager
        }

        npcCatalog.find(npcId).ifPresent(def -> {
            event.setCancelled(true);

            if (dialogueSessions.isActive(event.getPlayer().getUniqueId())) {
                return;
            }

            if (event.getHand() != EquipmentSlot.HAND) {
                return;
            }

            Input held = event.getPlayer().getCurrentInput();
            DialogueInput heldInput = new DialogueInput(
                    held.isForward(), held.isBackward(), held.isJump(), held.isSneak());
            if (conversations.start(event.getPlayer().getUniqueId(), def.id(), heldInput)) {
                return;
            }

            controller.openMenu(event.getPlayer().getUniqueId(),
                    def.id(),
                    Component.text(npcCatalog.displayNameOf(def.id()) + " Menu")
            );
        });
    }
}
