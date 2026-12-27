package io.github.kevinkowalczyk.adventara.campaign.domain;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.InvalidDefinitionException;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.exceptions.CampaignException;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.config.CampaignConfig;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.loader.CampaignLoader;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.mapper.CampaignMapper;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.validator.CampaignValidator;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.repository.YamlCampaignRepositoryImpl;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class YamlCampaignRepositoryImplTest {

    private static final CampaignId STORY_CAMPAIGN_ID = CampaignId.of("story");
    private static final CampaignId FIRST_CAMPAIGN_ID = CampaignId.of("first");
    private static final CampaignId SECOND_CAMPAIGN_ID = CampaignId.of("second");
    private static final String STORY_CAMPAIGN_FILE = "story.yml";
    private static final String CAMPAIGNS_FILE = "campaigns.yml";
    private static final QuestId CAMPAIGN_QUEST_NAME = QuestId.of("Campaign Quest");
    private static final QuestId STANDALONE_QUEST_NAME = QuestId.of("Standalone Quest");
    private static final QuestId UNKNOWN_ID = QuestId.of("missing");

    @Mock
    private CampaignLoader campaignLoader;

    @Mock
    private QuestCatalogQuery questService;

    @Nested
    class Constructor {

        @Test
        void buildsCampaignAndQuestIndexes() throws IOException {
            // Arrange
            givenConfiguredQuests();
            CampaignConfig storyCampaign = campaign(STORY_CAMPAIGN_ID.value(), CAMPAIGN_QUEST_NAME);
            when(campaignLoader.loadAll(List.of(STORY_CAMPAIGN_FILE)))
                    .thenReturn(List.of(storyCampaign));

            // Act
            CampaignRepository repository = new YamlCampaignRepositoryImpl(
                    campaignLoader,
                    new CampaignValidator(),
                    new CampaignMapper(),
                    questService,
                    List.of(STORY_CAMPAIGN_FILE)
            );

            // Assert
            assertThat(repository.findById(STORY_CAMPAIGN_ID))
                    .as("campaigns should be retrievable by their configured id")
                    .map(Campaign::quests)
                    .contains(List.of(CAMPAIGN_QUEST_NAME));
            assertThat(repository.findAll())
                    .as("all loaded campaign definitions should be retained")
                    .extracting(Campaign::id)
                    .containsExactly(STORY_CAMPAIGN_ID);
            assertThat(repository.getQuestIds(STORY_CAMPAIGN_ID))
                    .as("the campaign should retain its assigned quest names")
                    .containsExactly(CAMPAIGN_QUEST_NAME);
            assertThat(repository.findCampaignIdForQuest(CAMPAIGN_QUEST_NAME))
                    .as("a campaign quest should resolve to its owning campaign")
                    .contains(STORY_CAMPAIGN_ID);
            assertThat(repository.getStandaloneQuestIds())
                    .as("quests not assigned to a campaign should remain standalone")
                    .containsExactly(STANDALONE_QUEST_NAME);
        }

        @Test
        void rejectsAQuestAssignedToMultipleCampaigns() throws IOException {
            // Arrange
            givenConfiguredQuests();
            CampaignConfig first = campaign(FIRST_CAMPAIGN_ID.value(), CAMPAIGN_QUEST_NAME);
            CampaignConfig second = campaign(SECOND_CAMPAIGN_ID.value(), CAMPAIGN_QUEST_NAME);
            when(campaignLoader.loadAll(List.of(CAMPAIGNS_FILE))).thenReturn(List.of(first, second));

            // Act
            Throwable thrown = catchThrowable(() -> new YamlCampaignRepositoryImpl(
                    campaignLoader,
                    new CampaignValidator(),
                    new CampaignMapper(),
                    questService,
                    List.of(CAMPAIGNS_FILE)
            ));

            // Assert
            assertThat(thrown)
                    .as("a quest must belong to at most one campaign")
                    .isInstanceOf(InvalidDefinitionException.class)
                    .hasMessageContaining("already belongs to campaign " + FIRST_CAMPAIGN_ID);
        }

        @Test
        void wrapsLoaderIOExceptionWithItsOriginalCause() throws IOException {
            // Arrange
            IOException cause = new IOException("disk unavailable");
            when(campaignLoader.loadAll(List.of(STORY_CAMPAIGN_FILE))).thenThrow(cause);

            // Act
            Throwable thrown = catchThrowable(() -> new YamlCampaignRepositoryImpl(
                    campaignLoader,
                    new CampaignValidator(),
                    new CampaignMapper(),
                    questService,
                    List.of(STORY_CAMPAIGN_FILE)
            ));

            // Assert
            assertThat(thrown)
                    .as("loader failures should retain their original cause")
                    .isInstanceOf(CampaignException.class)
                    .hasCause(cause);
        }
    }

    @Nested
    class Queries {

        @Test
        void returnEmptyResultsWhenEntriesDoNotExist() throws IOException {
            // Arrange
            givenConfiguredQuests();
            when(campaignLoader.loadAll(List.of())).thenReturn(List.of());
            CampaignRepository repository = new YamlCampaignRepositoryImpl(
                    campaignLoader,
                    new CampaignValidator(),
                    new CampaignMapper(),
                    questService,
                    List.of()
            );

            // Act & Assert
            assertThat(repository.findById(CampaignId.of(UNKNOWN_ID.value())))
                    .as("unknown campaigns should not resolve to a definition")
                    .isEmpty();
            assertThat(repository.getQuestIds(CampaignId.of(UNKNOWN_ID.value())))
                    .as("unknown campaigns should not expose quest names")
                    .isEmpty();
            assertThat(repository.findCampaignIdForQuest(UNKNOWN_ID))
                    .as("unknown quests should not resolve to a campaign")
                    .isEmpty();
        }
    }

    private CampaignConfig campaign(String id, QuestId... questNames) {
        CampaignConfig campaign = new CampaignConfig();
        campaign.setId(id);
        campaign.setQuests(Stream.of(questNames).map(QuestId::value).toList());
        return campaign;
    }

    private void givenConfiguredQuests() {
        Map<QuestId, Quest> quests = Map.of(
                CAMPAIGN_QUEST_NAME, Quest.builder().build(),
                STANDALONE_QUEST_NAME, Quest.builder().build()
        );
        lenient().when(questService.playableQuests()).thenReturn(quests);
        when(questService.allQuests()).thenReturn(quests);
    }
}
