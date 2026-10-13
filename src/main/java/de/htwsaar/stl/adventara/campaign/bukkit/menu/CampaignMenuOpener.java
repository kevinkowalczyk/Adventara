package de.htwsaar.stl.adventara.campaign.bukkit.menu;

import de.htwsaar.stl.adventara.bukkit.gui.AdventaraMenu;
import de.htwsaar.stl.adventara.bukkit.gui.lore.Lore;
import de.htwsaar.stl.adventara.bukkit.gui.navigation.MenuOpener;
import de.htwsaar.stl.adventara.bukkit.gui.navigation.MenuTarget;
import de.htwsaar.stl.adventara.bukkit.gui.navigation.StoryMenuOpener;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

/** Connects the storybook and detail menus to shared menu navigation. */
@Component
@RequiredArgsConstructor
public class CampaignMenuOpener implements MenuOpener, StoryMenuOpener {

    private final CampaignMenuController controller;

    @Override
    public MenuTarget target() {
        return MenuTarget.CAMPAIGNS;
    }

    @Override
    public void open(Player player) {
        controller.openOverview(player, null);
    }

    @Override
    public Lore summary(UUID player) {
        return controller.summary(player);
    }

    @Override
    public void openTracked(Player player, AdventaraMenu parent) {
        controller.openTracked(player, parent);
    }

    @Override
    public void openStory(Player player, String campaignId, AdventaraMenu parent) {
        controller.openStory(player, campaignId, parent);
    }
}
