package de.htwsaar.stl.adventara.campaign.bukkit.menu;

import de.htwsaar.stl.adventara.bukkit.gui.MenuColor;
import de.htwsaar.stl.adventara.bukkit.gui.MenuOpener;
import de.htwsaar.stl.adventara.bukkit.gui.MenuTarget;
import de.htwsaar.stl.adventara.bukkit.gui.lore.Lore;
import de.htwsaar.stl.adventara.bukkit.gui.lore.LoreBuilder;
import de.htwsaar.stl.adventara.campaign.application.port.inbound.PlayerCampaignStateReader;
import de.htwsaar.stl.adventara.campaign.domain.CampaignRepository;
import de.htwsaar.stl.adventara.campaign.domain.CampaignStatus;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

/** Plugs the campaign menu into the hub and the header tabs. */
@Component
@RequiredArgsConstructor
public class CampaignMenuOpener implements MenuOpener {

    static final String IN_PROGRESS = "In progress: ";
    static final String NOTHING_TRACKED = "No story tracked yet.";

    private final CampaignGuiController controller;
    private final PlayerCampaignStateReader campaignState;
    private final CampaignRepository campaigns;

    @Override
    public MenuTarget target() {
        return MenuTarget.CAMPAIGNS;
    }

    @Override
    public void open(Player player) {
        controller.openMenu(player.getUniqueId());
    }

    @Override
    public Lore summary(UUID player) {
        LoreBuilder lore = new LoreBuilder();
        campaignState.getTrackedCampaign(player)
                .flatMap(campaigns::findById)
                .map(campaign -> campaign.getName() == null ? campaign.getId() : campaign.getName())
                .ifPresentOrElse(
                        name -> lore.text(IN_PROGRESS + name, MenuColor.ACTIVE),
                        () -> lore.text(NOTHING_TRACKED));
        int inProgress = campaignState.getCampaignIdsWithStatus(player, CampaignStatus.IN_PROGRESS).size();
        int completed = campaignState.getCampaignIdsWithStatus(player, CampaignStatus.COMPLETED).size();
        return lore.text(completed + " / " + campaigns.findAll().size() + " completed · "
                + inProgress + " in progress").build();
    }
}
