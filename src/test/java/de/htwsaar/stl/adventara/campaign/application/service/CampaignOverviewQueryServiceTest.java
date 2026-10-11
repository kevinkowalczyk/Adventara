package de.htwsaar.stl.adventara.campaign.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidance;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidanceAction;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidanceContact;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidanceState;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidanceStep;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignOverviewEntry;
import de.htwsaar.stl.adventara.campaign.domain.CampaignStatus;
import de.htwsaar.stl.adventara.campaign.domain.model.Campaign;
import de.htwsaar.stl.adventara.campaign.domain.model.CampaignRequirement;
import de.htwsaar.stl.adventara.campaign.domain.model.CampaignType;
import de.htwsaar.stl.adventara.quest.application.service.QuestStatusQueryService;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.testsupport.InMemoryCampaignGuidanceQuery;
import de.htwsaar.stl.adventara.testsupport.InMemoryCampaignRepository;
import de.htwsaar.stl.adventara.testsupport.InMemoryCampaignStateStore;
import de.htwsaar.stl.adventara.testsupport.InMemoryQuestStatusStore;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CampaignOverviewQueryServiceTest {

    private final UUID player = UUID.randomUUID();
    private final InMemoryCampaignStateStore campaigns = new InMemoryCampaignStateStore();
    private final InMemoryQuestStatusStore quests = new InMemoryQuestStatusStore();
    private final InMemoryCampaignGuidanceQuery guidance = new InMemoryCampaignGuidanceQuery();
    private final Campaign alarm = campaign("alarm", "The Ashwood Alarm", List.of("timber", "defend"));
    private final Campaign sequel = campaign("sequel", "Broken Banner", List.of("stones"));
    private final CampaignOverviewQueryService query = new CampaignOverviewQueryService(
            new CampaignStateQueryService(campaigns),
            new InMemoryCampaignRepository(List.of(alarm, sequel), Set.of()), guidance,
            new QuestStatusQueryService(quests));

    @Test
    void countsCompletedQuestsAndShowsActionOnlyOnTheTrackedStory() {
        campaigns.put(player, "alarm", CampaignStatus.IN_PROGRESS);
        campaigns.setTrackedCampaign(player, "alarm");
        quests.put(player, "timber", QuestStatus.COMPLETED);
        guidance.put(player, new CampaignGuidance(1, CampaignGuidanceState.AVAILABLE,
                Optional.of("alarm"), List.of(new CampaignGuidanceStep("defend", "Defend Ashwood",
                        CampaignGuidanceAction.UNLOCK_AT_NPC,
                        Optional.of(new CampaignGuidanceContact("farmer", "Farmer Elin")), List.of()))));

        List<CampaignOverviewEntry> result = query.overviewFor(player);

        assertThat(result.getFirst().completedQuestCount()).isEqualTo(1);
        assertThat(result.getFirst().totalQuestCount()).isEqualTo(2);
        assertThat(result.getFirst().nextGuidanceStep()).hasValueSatisfying(text ->
                assertThat(text).contains("Talk to", "Farmer Elin", "Defend Ashwood"));
        assertThat(result.get(1).nextGuidanceStep()).isEmpty();
        assertThat(result.get(1).status()).isEqualTo(CampaignStatus.LOCKED);
    }

    @Test
    void resolvesMissingPrerequisitesByCampaignNameAndDoesNotMutateState() {
        CampaignRequirement requirement = new CampaignRequirement();
        requirement.setType(CampaignType.CAMPAIGN_COMPLETED);
        requirement.setCampaign("alarm");
        sequel.setRequirements(List.of(requirement));

        assertThat(query.overviewFor(player).get(1).unmetRequirements())
                .containsExactly("The Ashwood Alarm");
        assertThat(campaigns.isDirty(player)).isFalse();
        campaigns.put(player, "alarm", CampaignStatus.COMPLETED);
        assertThat(query.overviewFor(player).get(1).unmetRequirements()).isEmpty();
    }

    private static Campaign campaign(String id, String name, List<String> questIds) {
        Campaign campaign = new Campaign();
        campaign.setId(id);
        campaign.setName(name);
        campaign.setQuests(questIds);
        return campaign;
    }
}
