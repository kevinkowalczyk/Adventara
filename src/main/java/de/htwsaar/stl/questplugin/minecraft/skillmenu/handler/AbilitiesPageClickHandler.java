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
public class AbilitiesPageClickHandler implements GuiPageClickHandler {

    private final SkillGuiService service;
    private final SkillGuiManager manager;

    @Override
    public GuiPage page() {
        return GuiPage.ABILITIES;
    }

    @Override
    public void handleClick(UUID player, SkillGuiMenu menu, int slot) {
        if (menu.isPageBack(slot)) {
            manager.get(player).ifPresent(m -> service.renderSkillMenu(m, player));
            return;
        }

        AbilityType abilityType = menu.getAbilityTypeForSlot(slot);
        if (abilityType == null) {
            return;
        }

        SkillType skillType = menu.getCurrentSkillType();
        manager.get(player).ifPresent(m -> service.renderAbilityLevels(m, player, skillType, abilityType));
    }
}