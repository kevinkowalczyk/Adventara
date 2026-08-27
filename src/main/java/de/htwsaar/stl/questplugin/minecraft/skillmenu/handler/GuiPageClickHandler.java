package de.htwsaar.stl.questplugin.minecraft.skillmenu.handler;

import de.htwsaar.stl.questplugin.minecraft.skillmenu.GuiPage;
import de.htwsaar.stl.questplugin.minecraft.skillmenu.SkillGuiMenu;

import java.util.UUID;

public interface GuiPageClickHandler {

    GuiPage page();

    void handleClick(UUID player, SkillGuiMenu menu, int slot);
}