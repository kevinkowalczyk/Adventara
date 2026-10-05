package de.htwsaar.stl.adventara.skills.bukkit.menu;

import de.htwsaar.stl.adventara.PlatformTaskScheduler;
import de.htwsaar.stl.adventara.skills.bukkit.menu.handler.GuiPageClickHandler;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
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
    private final PlatformTaskScheduler taskScheduler;

    public SkillGuiController(
            SkillGuiManager manager,
            SkillGuiService service,
            List<GuiPageClickHandler> handlers,
            PlatformTaskScheduler taskScheduler
    ) {
        this.taskScheduler = taskScheduler;
        this.manager = manager;
        this.service = service;
        this.handlers = handlers.stream()
                .collect(Collectors.toMap(GuiPageClickHandler::page, Function.identity()));
    }

    /** May be called from any thread; creation, rendering and opening run on the next player tick. */
    public void openMenu(UUID player) {
        taskScheduler.executeForPlayer(player, () -> openMenuInPlayerContext(player));
    }

    private void openMenuInPlayerContext(UUID player) {
        Player targetPlayer = Bukkit.getPlayer(player);

        if (targetPlayer == null) {
            return;
        }

        SkillGuiMenu menu = manager.open(player);
        service.renderSkillMenu(menu, player);
        targetPlayer.openInventory(menu.getInventory());
    }

    /** Close events already run in the player context; remove only their exact holder immediately. */
    public void closeMenu(UUID player, SkillGuiMenu menu) {
        manager.close(player, menu);
    }

    public void handleLeftClick(UUID player, SkillGuiMenu menu, int slot) {
        Inventory clickedInventory = menu.getInventory();
        taskScheduler.executeForPlayer(player, () -> {
            Player targetPlayer = Bukkit.getPlayer(player);
            if (targetPlayer == null || menu.getInventory() != clickedInventory
                    || targetPlayer.getOpenInventory().getTopInventory() != clickedInventory
                    || manager.get(player).filter(current -> current == menu).isEmpty()) {
                return;
            }
            handleLeftClickInPlayerContext(player, menu, slot);
            if (menu.getInventory() != clickedInventory
                    && targetPlayer.getOpenInventory().getTopInventory() == clickedInventory) {
                targetPlayer.openInventory(menu.getInventory());
                if (targetPlayer.getOpenInventory().getTopInventory() != menu.getInventory()) {
                    manager.close(player, menu);
                }
            }
        });
    }

    private void handleLeftClickInPlayerContext(UUID player, SkillGuiMenu menu, int slot) {
        GuiPageClickHandler handler = handlers.get(menu.getCurrentPage());

        if (handler != null) {
            handler.handleClick(player, menu, slot);
        }
    }
}