package de.htwsaar.stl.adventara.campaign.bukkit.menu;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidance;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidanceAction;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidanceContact;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidanceState;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidanceStep;
import de.htwsaar.stl.adventara.campaign.application.port.inbound.CampaignGuidanceQuery;
import de.htwsaar.stl.adventara.campaign.bukkit.menu.view.CampaignEntryView;
import de.htwsaar.stl.adventara.campaign.bukkit.menu.view.CampaignMenuView;
import de.htwsaar.stl.adventara.campaign.bukkit.menu.view.CampaignSectionView;
import de.htwsaar.stl.adventara.campaign.domain.CampaignRepository;
import de.htwsaar.stl.adventara.campaign.domain.CampaignStatus;
import de.htwsaar.stl.adventara.campaign.domain.model.Campaign;
import de.htwsaar.stl.adventara.campaign.domain.model.CampaignRequirement;
import de.htwsaar.stl.adventara.campaign.domain.model.CampaignType;
import de.htwsaar.stl.adventara.campaign.infrastructure.service.CampaignService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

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
    private CampaignGuidanceQuery guidanceQuery;
    private CampaignGuiService guiService;

    @BeforeEach
    void setUp() {
        campaignService = mock(CampaignService.class);
        campaignRepository = mock(CampaignRepository.class);
        guidanceQuery = mock(CampaignGuidanceQuery.class);
        when(guidanceQuery.getGuidance(any())).thenReturn(new CampaignGuidance(
                1L,
                CampaignGuidanceState.NO_TRACKED_CAMPAIGN,
                Optional.empty(),
                List.of()
        ));
        guiService = new CampaignGuiService(campaignService, campaignRepository, guidanceQuery);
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

    @Test
    void createView_ShouldExposeTrackedCampaignGuidanceInPreparedPresentation() {
        Campaign trackedCampaign = campaign(IN_PROGRESS_CAMPAIGN_ID, "Forest Story");
        when(campaignRepository.findAll()).thenReturn(List.of(trackedCampaign));
        givenStatus(IN_PROGRESS_CAMPAIGN_ID, CampaignStatus.IN_PROGRESS);
        when(campaignService.getTrackedCampaign(PLAYER_ID))
                .thenReturn(Optional.of(IN_PROGRESS_CAMPAIGN_ID));
        CampaignGuidance guidance = new CampaignGuidance(
                2L,
                CampaignGuidanceState.AVAILABLE,
                Optional.of(IN_PROGRESS_CAMPAIGN_ID),
                List.of(new CampaignGuidanceStep(
                        "timber_for_barricades",
                        "Timber for the Barricades",
                        CampaignGuidanceAction.UNLOCK_AT_NPC,
                        Optional.of(new CampaignGuidanceContact("farmer_elin", "Farmer Elin")),
                        List.of()
                ))
        );
        when(guidanceQuery.getGuidance(PLAYER_ID)).thenReturn(guidance);

        CampaignMenuView view = guiService.createView(PLAYER_ID);

        assertThat(view.guidance()).hasValueSatisfying(presentation -> {
            assertThat(presentation.heading()).isEqualTo("Next steps");
            assertThat(presentation.statusText())
                    .contains("tracked campaign");
            assertThat(presentation.highlightedStep())
                    .hasValue(presentation.orderedSteps().getFirst());
            assertThat(presentation.orderedSteps()).singleElement()
                    .asString()
                    .contains("Farmer Elin", "Timber for the Barricades", "Quest Journal");
        });
        verify(guidanceQuery).getGuidance(PLAYER_ID);
        verify(campaignService, never()).trackCampaign(any(), any());
        verify(campaignService, never()).updateStatus(any(), any(), any());
    }

    @Test
    void createView_ShouldHideGuidanceWhenItBelongsToAnotherCampaign() {
        Campaign trackedCampaign = campaign(IN_PROGRESS_CAMPAIGN_ID, "Forest Story");
        when(campaignRepository.findAll()).thenReturn(List.of(trackedCampaign));
        givenStatus(IN_PROGRESS_CAMPAIGN_ID, CampaignStatus.IN_PROGRESS);
        when(campaignService.getTrackedCampaign(PLAYER_ID))
                .thenReturn(Optional.of(IN_PROGRESS_CAMPAIGN_ID));
        when(guidanceQuery.getGuidance(PLAYER_ID)).thenReturn(new CampaignGuidance(
                2L,
                CampaignGuidanceState.AVAILABLE,
                Optional.of(AVAILABLE_CAMPAIGN_ID),
                List.of(new CampaignGuidanceStep(
                        "other_quest",
                        "Other Quest",
                        CampaignGuidanceAction.ACCEPT_FROM_JOURNAL,
                        Optional.empty(),
                        List.of()
                ))
        ));

        CampaignMenuView view = guiService.createView(PLAYER_ID);

        assertThat(view.guidance()).isEmpty();
    }

    /** Stubs the player's current status for one campaign. */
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
