package de.htwsaar.stl.adventara.bukkit.gui.hub;

import de.htwsaar.stl.adventara.bukkit.gui.guidance.GuidanceSidebarControl;
import de.htwsaar.stl.adventara.bukkit.gui.navigation.MenuNavigator;
import de.htwsaar.stl.adventara.bukkit.gui.navigation.MenuOpener;
import de.htwsaar.stl.adventara.bukkit.gui.navigation.MenuTarget;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class HubMenuOpener implements MenuOpener {

    private final MenuNavigator navigator;
    private final GuidanceSidebarControl sidebarControl;
    private final ObjectProvider<HubBannerProvider> bannerProvider;

    @Override
    public MenuTarget target() {
        return MenuTarget.HUB;
    }

    @Override
    public void open(Player player) {
        new HubMenu(player, navigator, sidebarControl, bannerProvider.stream().findFirst()).open(player);
    }
}
