package io.github.kevinkowalczyk.adventara.campaign.application.service;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidance;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceAction;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceContact;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceState;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceStep;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignOverviewEntry;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignRequirement;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignType;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestStatusQueryService;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryCampaignGuidanceQuery;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryCampaignRepository;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryCampaignLogRepository;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestLogRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CampaignOverviewQueryServiceTest {

    private final UUID player = UUID.randomUUID();
    private final InMemoryCampaignLogRepository campaigns = new InMemoryCampaignLogRepository();
    private final InMemoryQuestLogRepository quests = new InMemoryQuestLogRepository();
    private final InMemoryCampaignGuidanceQuery guidance = new InMemoryCampaignGuidanceQuery();
    private final Campaign alarm = campaign("alarm", "The Ashwood Alarm", List.of(QuestId.of("timber"), QuestId.of("defend")));
    private final Campaign sequel = campaign("sequel", "Broken Banner", List.of(QuestId.of("stones")));
    private final CampaignOverviewQueryService query = new CampaignOverviewQueryService(
            new CampaignStateQueryService(campaigns),
            new InMemoryCampaignRepository(List.of(alarm, sequel), Set.of()), guidance,
            new QuestStatusQueryService(quests));

    @Test
    void countsCompletedQuestsAndShowsActionOnlyOnTheTrackedStory() {
        // Arrange
        campaigns.seed(player, CampaignId.of("alarm"), CampaignStatus.IN_PROGRESS);
        campaigns.seedTracked(player, CampaignId.of("alarm"));
        quests.put(player, QuestId.of("timber"), QuestStatus.COMPLETED);
        guidance.put(player, new CampaignGuidance(1, CampaignGuidanceState.AVAILABLE,
                Optional.of(CampaignId.of("alarm")), List.of(new CampaignGuidanceStep(QuestId.of("defend"), "Defend Ashwood",
                        CampaignGuidanceAction.UNLOCK_AT_NPC,
                        Optional.of(new CampaignGuidanceContact(NpcId.of("farmer"), "Farmer Elin")), List.of()))));

        // Act
        List<CampaignOverviewEntry> result = query.overviewFor(player);

        // Assert
        assertThat(result.getFirst().completedQuestCount()).isEqualTo(1);
        assertThat(result.getFirst().totalQuestCount()).isEqualTo(2);
        assertThat(result.getFirst().nextGuidanceStep()).hasValueSatisfying(text ->
                assertThat(text).contains("Talk to", "Farmer Elin", "Defend Ashwood"));
        assertThat(result.get(1).nextGuidanceStep()).isEmpty();
        assertThat(result.get(1).status()).isEqualTo(CampaignStatus.LOCKED);
    }

    @Test
    void resolvesMissingPrerequisitesByCampaignNameAndDoesNotMutateState() {
        // Arrange
        CampaignRequirement requirement = new CampaignRequirement();
        requirement.setType(CampaignType.CAMPAIGN_COMPLETED);
        requirement.setCampaign(CampaignId.of("alarm"));
        sequel.setRequirements(List.of(requirement));

        // Act
        List<CampaignOverviewEntry> before = query.overviewFor(player);

        // Assert
        assertThat(before.get(1).unmetRequirements())
                .containsExactly("The Ashwood Alarm");
        assertThat(campaigns.isDirty(player)).isFalse();

        // Act
        campaigns.seed(player, CampaignId.of("alarm"), CampaignStatus.COMPLETED);

        // Assert
        assertThat(query.overviewFor(player).get(1).unmetRequirements()).isEmpty();
    }

    private static Campaign campaign(String id, String name, List<QuestId> questIds) {
        Campaign campaign = new Campaign();
        campaign.setId(CampaignId.of(id));
        campaign.setName(name);
        campaign.setQuests(questIds);
        return campaign;
    }
}
