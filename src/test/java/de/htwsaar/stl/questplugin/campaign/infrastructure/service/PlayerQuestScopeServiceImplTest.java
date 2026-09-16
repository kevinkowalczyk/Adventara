package de.htwsaar.stl.questplugin.campaign.infrastructure.service;

import de.htwsaar.stl.questplugin.campaign.domain.CampaignRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PlayerQuestScopeServiceImplTest {

    private static final UUID PLAYER_ID = UUID.fromString("6f88088a-e08e-4d36-b681-a33800f97ab0");
    private static final String CAMPAIGN_ID = "ashwood_alarm";
    private static final String STANDALONE_QUEST = "A Lumberjack's Day";
    private static final String CAMPAIGN_QUEST = "Defend Ashwood";

    private CampaignService campaignService;
    private CampaignRepository campaignRepository;
    private PlayerQuestScopeServiceImpl scopeService;

    @BeforeEach
    void setUp() {
        campaignService = mock(CampaignService.class);
        campaignRepository = mock(CampaignRepository.class);
        scopeService = new PlayerQuestScopeServiceImpl(campaignService, campaignRepository);
    }

    @Test
    void getCurrentQuestNames_ShouldCombineStandaloneAndTrackedCampaign() {
        // Arrange
        when(campaignRepository.getStandaloneQuestNames()).thenReturn(Set.of(STANDALONE_QUEST));
        when(campaignService.getTrackedCampaign(PLAYER_ID)).thenReturn(Optional.of(CAMPAIGN_ID));
        when(campaignRepository.getQuestNames(CAMPAIGN_ID)).thenReturn(List.of(CAMPAIGN_QUEST));

        // Act
        Set<String> questNames = scopeService.getCurrentQuestNames(PLAYER_ID);

        // Assert
        assertThat(questNames)
                .as("current scope should combine global side quests with the tracked story")
                .containsExactlyInAnyOrder(STANDALONE_QUEST, CAMPAIGN_QUEST);
    }

    @Test
    void getTrackedCampaignQuestNames_ShouldBeEmptyWithoutTrackedCampaign() {
        // Arrange
        when(campaignService.getTrackedCampaign(PLAYER_ID)).thenReturn(Optional.empty());

        // Act
        Set<String> questNames = scopeService.getTrackedCampaignQuestNames(PLAYER_ID);

        // Assert
        assertThat(questNames)
                .as("campaign-only scope should be empty when the player tracks no campaign")
                .isEmpty();
    }

    @Test
    void getAllActiveQuestNames_ShouldUsePlayableCampaignScope() {
        // Arrange
        Set<String> playableQuestNames = Set.of(STANDALONE_QUEST, CAMPAIGN_QUEST);
        when(campaignService.getPlayableQuestNames(PLAYER_ID)).thenReturn(playableQuestNames);

        // Act
        Set<String> questNames = scopeService.getAllActiveQuestNames(PLAYER_ID);

        // Assert
        assertThat(questNames)
                .as("all-active scope should use the service's authoritative playable quests")
                .isEqualTo(playableQuestNames);
    }
}
