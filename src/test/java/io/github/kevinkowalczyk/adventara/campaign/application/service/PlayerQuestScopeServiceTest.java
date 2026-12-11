package io.github.kevinkowalczyk.adventara.campaign.application.service;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.PlayerCampaignStateReader;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Availability;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PlayerQuestScopeServiceTest {

    private static final UUID PLAYER_ID = UUID.fromString("6f88088a-e08e-4d36-b681-a33800f97ab0");
    private static final CampaignId CAMPAIGN_ID = CampaignId.of("ashwood_alarm");
    private static final QuestId STANDALONE_QUEST = QuestId.of("A Lumberjack's Day");
    private static final QuestId CAMPAIGN_QUEST = QuestId.of("Defend Ashwood");

    private PlayerCampaignStateReader campaignState;
    private CampaignRepository campaignRepository;
    private QuestStatusQuery statusService;
    private QuestCatalogQuery questService;
    private PlayerQuestScopeService scopeService;

    @BeforeEach
    void setUp() {
        campaignState = mock(PlayerCampaignStateReader.class);
        campaignRepository = mock(CampaignRepository.class);
        statusService = mock(QuestStatusQuery.class);
        questService = mock(QuestCatalogQuery.class);
        scopeService = new PlayerQuestScopeService(
                statusService, campaignState, campaignRepository, questService);
    }

    @Nested
    class CurrentQuestIds {

        @Test
        void combinesStandaloneAndTrackedCampaignQuests() {
            // Arrange
            when(campaignRepository.getStandaloneQuestIds()).thenReturn(Set.of(STANDALONE_QUEST));
            when(campaignState.getTrackedCampaignId(PLAYER_ID)).thenReturn(Optional.of(CAMPAIGN_ID));
            when(campaignRepository.getQuestIds(CAMPAIGN_ID)).thenReturn(List.of(CAMPAIGN_QUEST));

            // Act
            Collection<QuestId> questIds = scopeService.getCurrentQuestIds(PLAYER_ID);

            // Assert
            assertThat(questIds)
                    .as("current scope should combine global side quests with the tracked story")
                    .containsExactlyInAnyOrder(STANDALONE_QUEST, CAMPAIGN_QUEST);
        }
    }

    @Nested
    class TrackedCampaignQuestIds {

        @Test
        void isEmptyWithoutTrackedCampaign() {
            // Arrange
            when(campaignState.getTrackedCampaignId(PLAYER_ID)).thenReturn(Optional.empty());

            // Act
            Collection<QuestId> questIds = scopeService.getTrackedCampaignQuestIds(PLAYER_ID);

            // Assert
            assertThat(questIds)
                    .as("campaign-only scope should be empty when the player tracks no campaign")
                    .isEmpty();
        }
    }

    @Nested
    class AllActiveQuestIds {

        @Test
        void containsStandaloneAndEveryInProgressCampaignQuest() {
            // Arrange
            when(campaignRepository.getStandaloneQuestIds()).thenReturn(Set.of(STANDALONE_QUEST));
            when(campaignState.getCampaignIdsWithStatus(PLAYER_ID, CampaignStatus.IN_PROGRESS))
                    .thenReturn(Set.of(CAMPAIGN_ID, CampaignId.of("untracked_story")));
            when(campaignRepository.getQuestIds(CAMPAIGN_ID)).thenReturn(List.of(CAMPAIGN_QUEST));
            when(campaignRepository.getQuestIds(CampaignId.of("untracked_story"))).thenReturn(List.of(QuestId.of("Second Story Quest")));

            // Act
            Collection<QuestId> questIds = scopeService.getAllActiveQuestIds(PLAYER_ID);

            // Assert
            assertThat(questIds)
                    .as("playability covers standalone quests and all running campaigns, not only the tracked one")
                    .containsExactlyInAnyOrder(STANDALONE_QUEST, CAMPAIGN_QUEST, QuestId.of("Second Story Quest"));
        }
    }

    @Nested
    class DialogueQuestIds {

        @Test
        void returnsOnlyStartedDialogueQuests() {
            // Arrange
            givenQuest(QuestId.of("active_dialogue"), Availability.DIALOGUE);
            givenQuest(QuestId.of("ready_dialogue"), Availability.DIALOGUE);
            givenQuest(QuestId.of("completed_dialogue"), Availability.DIALOGUE);
            givenQuest(QuestId.of("active_default"), Availability.DEFAULT);
            when(statusService.keysWithStatus(PLAYER_ID, QuestStatus.ACTIVE))
                    .thenReturn(Set.of(QuestId.of("active_dialogue"), QuestId.of("active_default")));
            when(statusService.keysWithStatus(PLAYER_ID, QuestStatus.READY))
                    .thenReturn(Set.of(QuestId.of("ready_dialogue")));
            when(statusService.keysWithStatus(PLAYER_ID, QuestStatus.COMPLETED))
                    .thenReturn(Set.of(QuestId.of("completed_dialogue")));

            // Act
            Collection<QuestId> questIds = scopeService.getDialogueQuestIds(PLAYER_ID);

            // Assert
            assertThat(questIds)
                    .as("dialogue quests should remain visible after acceptance and completion")
                    .containsExactlyInAnyOrder(QuestId.of("active_dialogue"), QuestId.of("ready_dialogue"), QuestId.of("completed_dialogue"))
                    .doesNotContain(QuestId.of("active_default"));
        }
    }

    private void givenQuest(QuestId questId, Availability availability) {
        Quest quest = Quest.builder()
                .id(questId)
                .method(availability)
                .build();
        when(questService.getQuest(questId)).thenReturn(Optional.of(quest));
    }
}
