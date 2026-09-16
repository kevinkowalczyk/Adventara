package de.htwsaar.stl.questplugin.campaign.bukkit.menu;

import de.htwsaar.stl.questplugin.campaign.bukkit.menu.view.CampaignEntryView;
import de.htwsaar.stl.questplugin.campaign.bukkit.menu.view.CampaignMenuView;
import de.htwsaar.stl.questplugin.campaign.bukkit.menu.view.CampaignSectionView;
import de.htwsaar.stl.questplugin.campaign.domain.CampaignRepository;
import de.htwsaar.stl.questplugin.campaign.domain.CampaignStatus;
import de.htwsaar.stl.questplugin.campaign.domain.model.Campaign;
import de.htwsaar.stl.questplugin.campaign.domain.model.CampaignRequirement;
import de.htwsaar.stl.questplugin.campaign.infrastructure.service.CampaignService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Builds immutable, read-only campaign menu views for Bukkit rendering. */
@Service
@RequiredArgsConstructor
public class CampaignGuiService {

    private static final List<CampaignStatus> SECTION_ORDER = List.of(
            CampaignStatus.IN_PROGRESS,
            CampaignStatus.AVAILABLE,
            CampaignStatus.LOCKED,
            CampaignStatus.COMPLETED
    );

    private final CampaignService campaignService;
    private final CampaignRepository campaignRepository;

    public CampaignMenuView createView(UUID playerId) {
        Optional<String> trackedCampaignId = campaignService.getTrackedCampaign(playerId);

        List<CampaignEntryView> entries = campaignRepository.findAll().stream()
                .map(campaign -> toEntry(playerId, campaign, trackedCampaignId))
                .sorted(Comparator.comparing(CampaignEntryView::name, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(CampaignEntryView::campaignId))
                .toList();

        List<CampaignSectionView> sections = SECTION_ORDER.stream()
                .map(status -> new CampaignSectionView(
                        status,
                        entries.stream()
                                .filter(entry -> entry.status() == status)
                                .toList()
                ))
                .toList();

        return new CampaignMenuView(sections);
    }

    public void render(CampaignGuiMenu menu, UUID playerId) {
        menu.render(createView(playerId));
    }

    private CampaignEntryView toEntry(
            UUID playerId,
            Campaign campaign,
            Optional<String> trackedCampaignId
    ) {
        CampaignStatus status = campaignService
                .getCampaignStatus(playerId, campaign.getId())
                .orElse(CampaignStatus.LOCKED);

        return new CampaignEntryView(
                campaign.getId(),
                displayName(campaign),
                campaign.getDescription() == null ? "" : campaign.getDescription(),
                status,
                status == CampaignStatus.IN_PROGRESS
                        && trackedCampaignId.filter(campaign.getId()::equals).isPresent(),
                campaign.getQuests() == null ? 0 : campaign.getQuests().size(),
                unmetRequirements(playerId, campaign, status)
        );
    }

    private List<String> unmetRequirements(
            UUID playerId,
            Campaign campaign,
            CampaignStatus status
    ) {
        if (status != CampaignStatus.LOCKED
                || campaign.getRequirements() == null
                || campaign.getRequirements().isEmpty()) {
            return List.of();
        }

        return campaign.getRequirements().stream()
                .filter(requirement -> !requirementMet(playerId, requirement))
                .map(CampaignRequirement::getCampaign)
                .map(this::campaignName)
                .toList();
    }

    private boolean requirementMet(UUID playerId, CampaignRequirement requirement) {
        return switch (requirement.getType()) {
            case CAMPAIGN_COMPLETED -> campaignService
                    .getCampaignStatus(playerId, requirement.getCampaign())
                    .filter(status -> status == CampaignStatus.COMPLETED)
                    .isPresent();
        };
    }

    private String campaignName(String campaignId) {
        return campaignRepository.findById(campaignId)
                .map(this::displayName)
                .orElse(campaignId);
    }

    private String displayName(Campaign campaign) {
        String name = campaign.getName();
        return name == null || name.isBlank() ? campaign.getId() : name;
    }
}
