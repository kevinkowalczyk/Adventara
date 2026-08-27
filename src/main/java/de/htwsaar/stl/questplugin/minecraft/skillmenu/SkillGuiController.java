package de.htwsaar.stl.questplugin.minecraft.skillmenu;

import de.htwsaar.stl.questplugin.minecraft.skillmenu.handler.GuiPageClickHandler;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class SkillGuiController {

    private final SkillGuiManager manager;
    private final SkillGuiService service;
    private final Map<GuiPage, GuiPageClickHandler> handlers;

    public SkillGuiController(SkillGuiManager manager,
                              SkillGuiService service,
                              List<GuiPageClickHandler> handlers) {
        this.manager = manager;
        this.service = service;
        this.handlers = handlers.stream()
                .collect(Collectors.toMap(GuiPageClickHandler::page, Function.identity()));
    }

    public void openMenu(UUID player) {
        SkillGuiMenu menu = manager.getOrCreate(player);
        Player targetPlayer = Bukkit.getPlayer(player);

        if (targetPlayer == null) {
            return;
        }

        targetPlayer.openInventory(menu.getInventory());
        manager.get(player).ifPresent(m -> service.renderSkillMenu(m, player));
    }

    public void closeMenu(UUID player) {
        manager.close(player);
    }

    public void handleLeftClick(UUID player, SkillGuiMenu menu, int slot) {
        GuiPageClickHandler handler = handlers.get(menu.getCurrentPage());

        if (handler != null) {
            handler.handleClick(player, menu, slot);
        }
    }
}