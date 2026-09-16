package de.htwsaar.stl.questplugin.campaign.bukkit.menu;

import de.htwsaar.stl.questplugin.campaign.bukkit.menu.view.CampaignEntryView;
import de.htwsaar.stl.questplugin.campaign.bukkit.menu.view.CampaignMenuView;
import de.htwsaar.stl.questplugin.campaign.bukkit.menu.view.CampaignSectionView;
import de.htwsaar.stl.questplugin.campaign.domain.CampaignRepository;
import de.htwsaar.stl.questplugin.campaign.domain.CampaignStatus;
import de.htwsaar.stl.questplugin.campaign.domain.model.Campaign;
import de.htwsaar.stl.questplugin.campaign.domain.model.CampaignRequirement;
import de.htwsaar.stl.questplugin.campaign.domain.model.CampaignType;
import de.htwsaar.stl.questplugin.campaign.infrastructure.service.CampaignService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CampaignGuiServiceTest {

    private static final UUID PLAYER_ID = UUID.fromString("8937443d-6dfc-4779-83b9-cf61d89677a5");
    private static final String IN_PROGRESS_CAMPAIGN_ID = "forest_story";
    private static final String AVAILABLE_CAMPAIGN_ID = "builder_story";
    private static final String LOCKED_CAMPAIGN_ID = "village_story";
    private static final String COMPLETED_CAMPAIGN_ID = "prologue";
    private static final String REQUIRED_CAMPAIGN_ID = "ancient_ruins";
    private static final String REQUIRED_CAMPAIGN_NAME = "Ancient Ruins";

    private CampaignService campaignService;
    private CampaignRepository campaignRepository;
    private CampaignGuiService guiService;

    @BeforeEach
    void setUp() {
        campaignService = mock(CampaignService.class);
        campaignRepository = mock(CampaignRepository.class);
        guiService = new CampaignGuiService(campaignService, campaignRepository);
    }

    @Test
    void createView_ShouldGroupCampaignsByStatusAndMarkTrackedCampaign() {
        // Arrange
        Campaign inProgressCampaign = campaign(IN_PROGRESS_CAMPAIGN_ID, "Forest Story");
        Campaign availableCampaign = campaign(AVAILABLE_CAMPAIGN_ID, "Builder Story");
        Campaign lockedCampaign = campaign(LOCKED_CAMPAIGN_ID, "Village Story");
        Campaign completedCampaign = campaign(COMPLETED_CAMPAIGN_ID, "Prologue");
        when(campaignRepository.findAll()).thenReturn(List.of(
                completedCampaign,
                lockedCampaign,
                availableCampaign,
                inProgressCampaign
        ));
        givenStatus(IN_PROGRESS_CAMPAIGN_ID, CampaignStatus.IN_PROGRESS);
        givenStatus(AVAILABLE_CAMPAIGN_ID, CampaignStatus.AVAILABLE);
        givenStatus(LOCKED_CAMPAIGN_ID, CampaignStatus.LOCKED);
        givenStatus(COMPLETED_CAMPAIGN_ID, CampaignStatus.COMPLETED);
        when(campaignService.getTrackedCampaign(PLAYER_ID))
                .thenReturn(Optional.of(IN_PROGRESS_CAMPAIGN_ID));

        // Act
        CampaignMenuView view = guiService.createView(PLAYER_ID);

        // Assert
        assertThat(view.sections())
                .as("campaign sections should use the player-facing status order")
                .extracting(CampaignSectionView::status)
                .containsExactly(
                        CampaignStatus.IN_PROGRESS,
                        CampaignStatus.AVAILABLE,
                        CampaignStatus.LOCKED,
                        CampaignStatus.COMPLETED
                );
        assertThat(view.entries(CampaignStatus.IN_PROGRESS))
                .as("in-progress section should identify the tracked campaign")
                .singleElement()
                .satisfies(entry -> {
                    assertThat(entry.campaignId()).isEqualTo(IN_PROGRESS_CAMPAIGN_ID);
                    assertThat(entry.tracked()).isTrue();
                });
        assertThat(view.entries(CampaignStatus.AVAILABLE))
                .extracting(CampaignEntryView::campaignId)
                .containsExactly(AVAILABLE_CAMPAIGN_ID);
        assertThat(view.entries(CampaignStatus.LOCKED))
                .extracting(CampaignEntryView::campaignId)
                .containsExactly(LOCKED_CAMPAIGN_ID);
        assertThat(view.entries(CampaignStatus.COMPLETED))
                .extracting(CampaignEntryView::campaignId)
                .containsExactly(COMPLETED_CAMPAIGN_ID);
        verify(campaignService, never()).updateStatus(any(), any(), any());
        verify(campaignService, never()).trackCampaign(any(), any());
        verify(campaignService, never()).clearTrackedCampaign(any());
    }

    @Test
    void createView_ShouldExposeUnmetRequirementsForLockedCampaign() {
        // Arrange
        Campaign lockedCampaign = campaign(LOCKED_CAMPAIGN_ID, "Village Story");
        CampaignRequirement requirement = new CampaignRequirement();
        requirement.setType(CampaignType.CAMPAIGN_COMPLETED);
        requirement.setCampaign(REQUIRED_CAMPAIGN_ID);
        lockedCampaign.setRequirements(List.of(requirement));
        when(campaignRepository.findAll()).thenReturn(List.of(lockedCampaign));
        when(campaignRepository.findById(REQUIRED_CAMPAIGN_ID))
                .thenReturn(Optional.of(campaign(REQUIRED_CAMPAIGN_ID, REQUIRED_CAMPAIGN_NAME)));
        givenStatus(LOCKED_CAMPAIGN_ID, CampaignStatus.LOCKED);
        givenStatus(REQUIRED_CAMPAIGN_ID, CampaignStatus.IN_PROGRESS);

        // Act
        CampaignMenuView view = guiService.createView(PLAYER_ID);

        // Assert
        assertThat(view.entries(CampaignStatus.LOCKED))
                .as("locked campaign should expose only requirements that are not fulfilled")
                .singleElement()
                .extracting(CampaignEntryView::unmetRequirements)
                .isEqualTo(List.of(REQUIRED_CAMPAIGN_NAME));
    }

    @Test
    void createView_ShouldTreatMissingPlayerStatusAsLocked() {
        // Arrange
        Campaign campaignWithoutStatus = campaign(LOCKED_CAMPAIGN_ID, "Village Story");
        when(campaignRepository.findAll()).thenReturn(List.of(campaignWithoutStatus));
        when(campaignService.getCampaignStatus(PLAYER_ID, LOCKED_CAMPAIGN_ID))
                .thenReturn(Optional.empty());

        // Act
        CampaignMenuView view = guiService.createView(PLAYER_ID);

        // Assert
        assertThat(view.entries(CampaignStatus.LOCKED))
                .as("configured campaign without loaded player status should remain non-selectable")
                .extracting(CampaignEntryView::campaignId)
                .containsExactly(LOCKED_CAMPAIGN_ID);
    }

    private void givenStatus(String campaignId, CampaignStatus status) {
        when(campaignService.getCampaignStatus(PLAYER_ID, campaignId))
                .thenReturn(Optional.of(status));
    }

    private Campaign campaign(String campaignId, String campaignName) {
        Campaign campaign = new Campaign();
        campaign.setId(campaignId);
        campaign.setName(campaignName);
        campaign.setDescription(campaignName + " description");
        campaign.setRequirements(List.of());
        campaign.setQuests(List.of());
        campaign.setNextCampaigns(List.of());
        return campaign;
    }
}
