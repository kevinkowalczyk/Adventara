package de.htwsaar.stl.questplugin.minecraft.skillmenu.handler;

import de.htwsaar.stl.questplugin.minecraft.skillmenu.GuiPage;
import de.htwsaar.stl.questplugin.minecraft.skillmenu.SkillGuiManager;
import de.htwsaar.stl.questplugin.minecraft.skillmenu.SkillGuiMenu;
import de.htwsaar.stl.questplugin.minecraft.skillmenu.SkillGuiService;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class SkillsPageClickHandler implements GuiPageClickHandler {

    private final SkillGuiService service;
    private final SkillGuiManager manager;

    @Override
    public GuiPage page() {
        return GuiPage.SKILLS;
    }

    @Override
    public void handleClick(UUID player, SkillGuiMenu menu, int slot) {
        SkillType skillType = menu.getSkillTypeForSlot(slot);

        if (skillType == null) {
            return;
        }

        manager.get(player).ifPresent(m -> service.renderAbilityMenu(m, player, skillType));
    }
}