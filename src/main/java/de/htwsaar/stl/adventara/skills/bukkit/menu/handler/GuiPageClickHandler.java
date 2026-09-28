package de.htwsaar.stl.adventara.skills.bukkit.menu.handler;

import de.htwsaar.stl.adventara.skills.bukkit.menu.GuiPage;
import de.htwsaar.stl.adventara.skills.bukkit.menu.SkillGuiMenu;

import java.util.UUID;

public interface GuiPageClickHandler {

    GuiPage page();

    void handleClick(UUID player, SkillGuiMenu menu, int slot);
}