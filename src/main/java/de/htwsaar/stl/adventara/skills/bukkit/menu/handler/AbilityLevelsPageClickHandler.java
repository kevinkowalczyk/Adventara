package de.htwsaar.stl.adventara.skills.bukkit.menu.handler;

import de.htwsaar.stl.adventara.skills.bukkit.menu.GuiPage;
import de.htwsaar.stl.adventara.skills.bukkit.menu.SkillGuiManager;
import de.htwsaar.stl.adventara.skills.bukkit.menu.SkillGuiMenu;
import de.htwsaar.stl.adventara.skills.bukkit.menu.SkillGuiService;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AbilityLevelsPageClickHandler implements GuiPageClickHandler {

    private final SkillGuiService service;
    private final SkillGuiManager manager;

    @Override
    public GuiPage page() {
        return GuiPage.ABILITY_LEVELS;
    }

    @Override
    public void handleClick(UUID player, SkillGuiMenu menu, int slot) {

        if (menu.isPageBack(slot)) {

            if (menu.getCurrentLevelsPage() == 0) {
                SkillType skillType = menu.getCurrentSkillType();
                manager.get(player).ifPresent(m -> service.renderAbilityMenu(m, skillType));
                return;
            }

            menu.decreaseLevelsPage();

            manager.get(player).ifPresent(m ->
                    service.renderAbilityLevels(
                            m, player, menu.getCurrentSkillType(), menu.getCurrentAbilityType())
            );
        }

        if (menu.isNextPage(slot)) {
            menu.increaseLevelsPage();
            SkillType skillType = menu.getCurrentSkillType();
            AbilityType abilityType = menu.getCurrentAbilityType();
            manager.get(player).ifPresent(m -> service.renderAbilityLevels(m, player, skillType, abilityType));
        }
    }
}