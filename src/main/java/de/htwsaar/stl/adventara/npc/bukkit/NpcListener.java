package de.htwsaar.stl.adventara.npc.bukkit;

import de.htwsaar.stl.adventara.dialogue.bukkit.DialogueSessionService;
import de.htwsaar.stl.adventara.npc.bukkit.menu.NpcQuestGuiController;
import de.htwsaar.stl.adventara.npc.domain.repository.NpcRepository;
import net.kyori.adventure.text.Component;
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
    private final NpcRepository npcRepository;
    private final DialogueSessionService dialogueSessions;
    private final NamespacedKey npcIdKey;

    public NpcListener(
            JavaPlugin plugin,
            NpcQuestGuiController controller,
            NpcRepository npcRepository,
            DialogueSessionService dialogueSessions
    ) {
        this.controller = controller;
        this.npcRepository = npcRepository;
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

        npcRepository.find(npcId).ifPresent(def -> {
            event.setCancelled(true);

            if (dialogueSessions.isActive(event.getPlayer().getUniqueId())) {
                return;
            }

            if (event.getHand() != EquipmentSlot.HAND) {
                return;
            }

            if (dialogueSessions.start(event.getPlayer().getUniqueId(), def.getId())) {
                return;
            }

            controller.openMenu(event.getPlayer().getUniqueId(),
                    def.getId(),
                    Component.text(def.getDisplayName() + " Menu")
            );
        });
    }
}
