package de.htwsaar.stl.questplugin.campaign.bukkit.menu.view;

import de.htwsaar.stl.questplugin.campaign.domain.CampaignStatus;

import java.util.List;

/** Immutable status group rendered as one row of the campaign inventory. */
public record CampaignSectionView(
        CampaignStatus status,
        List<CampaignEntryView> entries
) {
    public CampaignSectionView {
        entries = List.copyOf(entries);
    }
}
