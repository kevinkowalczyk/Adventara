package de.htwsaar.stl.questplugin.minecraft.listener;

import de.htwsaar.stl.questplugin.minecraft.menu.npc.NpcQuestGuiController;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NpcListener implements Listener {

    private final NpcQuestGuiController controller;

    @EventHandler
    public void onNpcClick(PlayerInteractEntityEvent event) {
        if (!(event.getRightClicked() instanceof Villager npc)) {
            return;
        }

        // hard coded for now
        if (!npc.getName().equals("miner")) {
            return;
        }

        event.setCancelled(true);

        controller.openMenu(event.getPlayer().getUniqueId(), "miner", net.kyori.adventure.text.Component.text("Miner Menu"));
    }
}