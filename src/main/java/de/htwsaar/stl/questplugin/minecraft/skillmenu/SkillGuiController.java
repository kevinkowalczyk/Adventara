package de.htwsaar.stl.questplugin.minecraft.skillmenu;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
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

    public void handleLeftClick(UUID player, SkillGuiMenu menu, int slot) {

        if (menu.isSkillsPage()) {

            SkillType skillType = menu.getSkillTypeForSlot(slot);

            if (skillType == null) {
                return;
            }

            renderAbilityMenu(player, skillType);
            return;
        }

        if (menu.isAbilitiesPage()) {

            AbilityType abilityType = menu.getAbilityTypeForSlot(slot);

            if (menu.isPageBack(slot)) {
                renderSkillMenu(player);
                return;
            }

            if (abilityType == null) {
                return;
            }

            SkillType skillType = menu.getCurrentSkillType();

            renderAbilityLevels(player, skillType, abilityType);
            return;
        }

        if (menu.isLevelsPage()) {

            if (menu.isNextPage(slot)) {
                menu.increaseLevelsPage();
                renderAbilityLevels(player, menu.getCurrentSkillType(), menu.getCurrentAbilityType());
            }

            if (menu.isPageBack(slot)) {

                if (menu.getCurrentLevelsPage() == 0) {
                    renderAbilityMenu(player, menu.getCurrentSkillType());
                    return;
                }

                menu.decreaseLevelsPage();
                renderAbilityLevels(player, menu.getCurrentSkillType(), menu.getCurrentAbilityType());
            }
        }
    }

    private void renderAbilityLevels(UUID player, SkillType skillType, AbilityType abilityType) {
        manager.get(player).ifPresent(menu ->
                service.renderAbilityLevels(menu, player, skillType, abilityType)
        );
    }

    private void renderSkillMenu(UUID player) {
        manager.get(player).ifPresent(menu -> {
            service.renderSkillMenu(menu, player);
        });
    }

    private void renderAbilityMenu(UUID player, SkillType skillType) {
        manager.get(player).ifPresent(menu -> {
            service.renderAbilityMenu(menu, player, skillType);
        });
    }
}