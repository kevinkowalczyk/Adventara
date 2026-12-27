package io.github.kevinkowalczyk.adventara.dialogue.bukkit.listener;

import io.github.kevinkowalczyk.adventara.npc.bukkit.NpcKeys;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.inbound.DialogueConversationUseCase;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.inbound.DialogueSessionQuery;
import io.github.kevinkowalczyk.adventara.dialogue.domain.session.DialogueInput;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound.NpcQuestMenuPort;
import io.github.kevinkowalczyk.adventara.npc.application.port.inbound.NpcCatalogQuery;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestProgressRecorder;
import java.util.UUID;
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

    private final NpcQuestMenuPort menus;
    private final NpcCatalogQuery npcCatalog;
    private final DialogueConversationUseCase conversations;
    private final DialogueSessionQuery dialogueSessions;
    private final QuestProgressRecorder progressRecorder;
    private final NamespacedKey npcIdKey;

    public NpcListener(
            JavaPlugin plugin,
            NpcQuestMenuPort menus,
            NpcCatalogQuery npcCatalog,
            DialogueConversationUseCase conversations,
            DialogueSessionQuery dialogueSessions,
            QuestProgressRecorder progressRecorder
    ) {
        this.menus = menus;
        this.npcCatalog = npcCatalog;
        this.conversations = conversations;
        this.dialogueSessions = dialogueSessions;
        this.progressRecorder = progressRecorder;
        this.npcIdKey = NpcKeys.npcId(plugin);
    }

    @EventHandler
    public void onNpcClick(PlayerInteractEntityEvent event) {
        Entity clicked = event.getRightClicked();

        String npcId = clicked.getPersistentDataContainer()
                .get(npcIdKey, PersistentDataType.STRING);

        if (npcId == null || npcId.isBlank()) {
            return; // no Quest-NPC, normal Villager
        }

        npcCatalog.find(NpcId.of(npcId)).ifPresent(def -> {
            event.setCancelled(true);

            UUID playerId = event.getPlayer().getUniqueId();
            if (dialogueSessions.isActive(playerId)) {
                return;
            }

            if (event.getHand() != EquipmentSlot.HAND) {
                return;
            }

            Input held = event.getPlayer().getCurrentInput();
            DialogueInput heldInput = new DialogueInput(
                    held.isForward(), held.isBackward(), held.isJump(), held.isSneak());
            // Credit the talk within the click itself: a quest offered here can only be accepted later.
            switch (conversations.start(playerId, def.id(), heldInput)) {
                case STARTED -> progressRecorder.onNpcTalk(playerId, def.id());
                case BLOCKED -> { }
                case NO_DIALOGUE -> {
                    progressRecorder.onNpcTalk(playerId, def.id());
                    menus.open(playerId, def.id(), npcCatalog.displayNameOf(def.id()));
                }
            }
        });
    }
}
