package de.htwsaar.stl.adventara.bukkit.gui.hub;

import de.htwsaar.stl.adventara.bukkit.gui.GuidanceSidebarControl;
import de.htwsaar.stl.adventara.bukkit.gui.MenuNavigator;
import de.htwsaar.stl.adventara.bukkit.gui.MenuOpener;
import de.htwsaar.stl.adventara.bukkit.gui.MenuTarget;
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
