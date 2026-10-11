package de.htwsaar.stl.adventara.campaign.bukkit.menu;

import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidance;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidancePresentation;
import de.htwsaar.stl.adventara.campaign.application.port.inbound.CampaignGuidanceQuery;
import de.htwsaar.stl.adventara.campaign.application.service.CampaignGuidancePresenter;
import de.htwsaar.stl.adventara.campaign.bukkit.menu.view.CampaignEntryView;
import de.htwsaar.stl.adventara.campaign.bukkit.menu.view.CampaignMenuView;
import de.htwsaar.stl.adventara.campaign.bukkit.menu.view.CampaignSectionView;
import de.htwsaar.stl.adventara.campaign.domain.CampaignRepository;
import de.htwsaar.stl.adventara.campaign.domain.CampaignStatus;
import de.htwsaar.stl.adventara.campaign.domain.model.Campaign;
import de.htwsaar.stl.adventara.campaign.domain.model.CampaignRequirement;
import de.htwsaar.stl.adventara.campaign.application.port.inbound.PlayerCampaignStateReader;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Builds immutable, read-only campaign menu views for Bukkit rendering. */
@Component
public class CampaignGuiService {

    private static final List<CampaignStatus> SECTION_ORDER = List.of(
            CampaignStatus.IN_PROGRESS,
            CampaignStatus.AVAILABLE,
            CampaignStatus.LOCKED,
            CampaignStatus.COMPLETED
    );

    private final PlayerCampaignStateReader campaignState;
    private final CampaignRepository campaignRepository;
    private final CampaignGuidanceQuery guidanceQuery;
    private final CampaignGuidancePresenter guidancePresenter = new CampaignGuidancePresenter();

    public CampaignGuiService(
            PlayerCampaignStateReader campaignState,
            CampaignRepository campaignRepository,
            CampaignGuidanceQuery guidanceQuery
    ) {
        this.campaignState = campaignState;
        this.campaignRepository = campaignRepository;
        this.guidanceQuery = guidanceQuery;
    }

    public CampaignMenuView createView(UUID playerId) {
        Optional<String> trackedCampaignId = campaignState.getTrackedCampaign(playerId);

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

        CampaignGuidance guidance = guidanceQuery.getGuidance(playerId);
        Optional<CampaignGuidancePresentation> presentation = guidance.campaignId().isEmpty()
                || guidance.campaignId().equals(trackedCampaignId)
                ? Optional.of(guidancePresenter.present(guidance))
                : Optional.empty();
        return new CampaignMenuView(sections, presentation);
    }

    public void render(CampaignGuiMenu menu, UUID playerId) {
        menu.render(createView(playerId));
    }

    /** Copies one campaign's displayable fields and its current player-specific state. */
    private CampaignEntryView toEntry(
            UUID playerId,
            Campaign campaign,
            Optional<String> trackedCampaignId
    ) {
        CampaignStatus status = campaignState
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

    /** Resolves only unmet requirements for campaigns that are currently locked. */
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

    /** Checks the supported campaign-completion requirement against current status. */
    private boolean requirementMet(UUID playerId, CampaignRequirement requirement) {
        return switch (requirement.getType()) {
            case CAMPAIGN_COMPLETED -> campaignState
                    .getCampaignStatus(playerId, requirement.getCampaign())
                    .filter(status -> status == CampaignStatus.COMPLETED)
                    .isPresent();
        };
    }

    /** Uses the configured campaign name, falling back to its stable identifier. */
    private String campaignName(String campaignId) {
        return campaignRepository.findById(campaignId)
                .map(this::displayName)
                .orElse(campaignId);
    }

    /** Preserves a configured campaign name while providing a safe missing-name fallback. */
    private String displayName(Campaign campaign) {
        String name = campaign.getName();
        return name == null || name.isBlank() ? campaign.getId() : name;
    }
}
