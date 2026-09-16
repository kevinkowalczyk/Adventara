package de.htwsaar.stl.questplugin.campaign.bukkit.menu.view;

import de.htwsaar.stl.questplugin.campaign.domain.CampaignStatus;

import java.util.List;

/** Immutable snapshot rendered by a campaign inventory without mutating player data. */
public record CampaignMenuView(List<CampaignSectionView> sections) {

    public CampaignMenuView {
        sections = List.copyOf(sections);
    }

    public List<CampaignEntryView> entries(CampaignStatus status) {
        return sections.stream()
                .filter(section -> section.status() == status)
                .findFirst()
                .map(CampaignSectionView::entries)
                .orElseGet(List::of);
    }
}
