package de.htwsaar.stl.adventara.campaign.bukkit.menu.view;

import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidancePresentation;
import de.htwsaar.stl.adventara.campaign.domain.CampaignStatus;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Immutable snapshot rendered by a campaign inventory without mutating player data. */
public record CampaignMenuView(
        List<CampaignSectionView> sections,
        Optional<CampaignGuidancePresentation> guidance
) {

    public CampaignMenuView {
        sections = List.copyOf(sections);
        Objects.requireNonNull(guidance, "guidance");
    }

    public CampaignMenuView(List<CampaignSectionView> sections) {
        this(sections, Optional.empty());
    }

    public List<CampaignEntryView> entries(CampaignStatus status) {
        return sections.stream()
                .filter(section -> section.status() == status)
                .findFirst()
                .map(CampaignSectionView::entries)
                .orElseGet(List::of);
    }
}
