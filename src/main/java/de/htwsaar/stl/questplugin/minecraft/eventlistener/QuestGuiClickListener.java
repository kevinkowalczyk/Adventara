package de.htwsaar.stl.questplugin.minecraft.eventlistener;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.events.RefreshQuestMenuEvent;
import de.htwsaar.stl.questplugin.events.status.QuestInteractionEvent;
import de.htwsaar.stl.questplugin.minecraft.menu.QuestGuiMenu;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class QuestGuiClickListener implements Listener {

    private final EventBus eventBus;

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof QuestGuiMenu holder) ) {
            return;
        }

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        event.setCancelled(true);

        String questName = holder.getQuestNameForSlot(event.getSlot());

        if (questName == null) {
            return;
        }

        eventBus.post(new QuestInteractionEvent(player.getUniqueId(), questName));
        eventBus.post(new RefreshQuestMenuEvent(player.getUniqueId()));
    }
}