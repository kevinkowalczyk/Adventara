package de.htwsaar.stl.adventara.campaign.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import de.htwsaar.stl.adventara.campaign.application.model.CampaignPath;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignPathNode;
import de.htwsaar.stl.adventara.campaign.domain.model.Campaign;
import de.htwsaar.stl.adventara.quest.application.service.QuestStatusQueryService;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.testsupport.InMemoryCampaignRepository;
import de.htwsaar.stl.adventara.testsupport.InMemoryQuestDefinitions;
import de.htwsaar.stl.adventara.testsupport.InMemoryQuestStatusStore;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CampaignPathQueryServiceTest {

    private final UUID player = UUID.randomUUID();
    private final InMemoryQuestStatusStore statuses = new InMemoryQuestStatusStore();
    private final Campaign campaign = campaign();
    private final CampaignPathQueryService query = new CampaignPathQueryService(
            new InMemoryCampaignRepository(List.of(campaign), Set.of()),
            InMemoryQuestDefinitions.catalogOf(List.of(
                    Quest.builder().id("timber").name("Timber").build(),
                    Quest.builder().id("defend").name("Defend Ashwood").build(),
                    Quest.builder().id("nameless").name(" ").build())),
            new QuestStatusQueryService(statuses));

    @Test
    void preservesConfiguredOrderAndCopiesPlayerStatuses() {
        statuses.put(player, "timber", QuestStatus.COMPLETED);
        statuses.put(player, "defend", QuestStatus.ACTIVE);

        CampaignPath path = query.pathOf(player, "alarm").orElseThrow();

        assertThat(path.campaignId()).isEqualTo("alarm");
        assertThat(path.name()).isEqualTo("The Ashwood Alarm");
        assertThat(path.nodes()).extracting(
                CampaignPathNode::questId, CampaignPathNode::questName, CampaignPathNode::status)
                .containsExactly(
                        tuple("defend", "Defend Ashwood", QuestStatus.ACTIVE),
                        tuple("timber", "Timber", QuestStatus.COMPLETED),
                        tuple("missing", "missing", QuestStatus.LOCKED),
                        tuple("nameless", "nameless", QuestStatus.LOCKED));
        statuses.put(player, "defend", QuestStatus.COMPLETED);
        campaign.getQuests().clear();
        assertThat(path.nodes()).hasSize(4);
        assertThat(path.nodes().getFirst().status()).isEqualTo(QuestStatus.ACTIVE);
    }

    @Test
    void missingDefinitionStaysLockedEvenWithStalePlayerStatus() {
        statuses.put(player, "missing", QuestStatus.ACTIVE);

        assertThat(query.pathOf(player, "alarm").orElseThrow().nodes().get(2).status())
                .isEqualTo(QuestStatus.LOCKED);
    }

    @Test
    void unknownCampaignHasNoPathAndMissingNameUsesId() {
        assertThat(query.pathOf(player, "unknown")).isEmpty();
        campaign.setName(null);
        assertThat(query.pathOf(player, "alarm").orElseThrow().name()).isEqualTo("alarm");
    }

    private static Campaign campaign() {
        Campaign campaign = new Campaign();
        campaign.setId("alarm");
        campaign.setName("The Ashwood Alarm");
        campaign.setQuests(new ArrayList<>(List.of("defend", "timber", "missing", "nameless")));
        return campaign;
    }
}
