package de.htwsaar.stl.questplugin.campaign.bukkit.menu.view;

import de.htwsaar.stl.questplugin.campaign.domain.CampaignStatus;

import java.util.List;

/** Immutable player-facing representation of one campaign menu entry. */
public record CampaignEntryView(
        String campaignId,
        String name,
        String description,
        CampaignStatus status,
        boolean tracked,
        int questCount,
        List<String> unmetRequirements
) {
    public CampaignEntryView {
        unmetRequirements = List.copyOf(unmetRequirements);
    }
}
