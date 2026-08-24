package de.htwsaar.stl.questplugin.minecraft.skillmenu;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class SkillGuiController {

    private final EventBus eventBus;
    private final SkillGuiManager manager;
    private final SkillGuiService service;

    public void openMenu(UUID player) {
        SkillGuiMenu menu = manager.getOrCreate(player);

        Player targetPlayer = Bukkit.getPlayer(player);

        if (targetPlayer == null) {
            return;
        }

        targetPlayer.openInventory(menu.getInventory());

        renderSkillMenu(player);
    }

    public void closeMenu(UUID player) {
        manager.close(player);
    }

    private void renderSkillMenu(UUID player) {

        manager.get(player).ifPresent(menu -> {
            service.renderSkillMenu(menu, player);
        });
    }
}
