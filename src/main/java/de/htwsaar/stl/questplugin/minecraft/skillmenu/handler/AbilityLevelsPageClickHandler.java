package de.htwsaar.stl.questplugin.minecraft.skillmenu.handler;

import de.htwsaar.stl.questplugin.minecraft.skillmenu.GuiPage;
import de.htwsaar.stl.questplugin.minecraft.skillmenu.SkillGuiManager;
import de.htwsaar.stl.questplugin.minecraft.skillmenu.SkillGuiMenu;
import de.htwsaar.stl.questplugin.minecraft.skillmenu.SkillGuiService;
import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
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
                manager.get(player).ifPresent(m -> service.renderAbilityMenu(m, player, skillType));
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