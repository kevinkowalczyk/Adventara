package io.github.kevinkowalczyk.adventara.campaign.application.service;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignPath;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignPathNode;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestStatusQueryService;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryCampaignRepository;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestDefinitions;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestLogRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CampaignPathQueryServiceTest {

    private final UUID player = UUID.randomUUID();
    private final InMemoryQuestLogRepository statuses = new InMemoryQuestLogRepository();
    private final Campaign campaign = campaign();
    private final CampaignPathQueryService query = new CampaignPathQueryService(
            new InMemoryCampaignRepository(List.of(campaign), Set.of()),
            InMemoryQuestDefinitions.catalogOf(List.of(
                    Quest.builder().id(QuestId.of("timber")).name("Timber").build(),
                    Quest.builder().id(QuestId.of("defend")).name("Defend Ashwood").build(),
                    Quest.builder().id(QuestId.of("nameless")).name(" ").build())),
            new QuestStatusQueryService(statuses));

    @Test
    void preservesConfiguredOrderAndCopiesPlayerStatuses() {
        // Arrange
        statuses.put(player, QuestId.of("timber"), QuestStatus.COMPLETED);
        statuses.put(player, QuestId.of("defend"), QuestStatus.ACTIVE);

        // Act
        CampaignPath path = query.pathOf(player, CampaignId.of("alarm")).orElseThrow();

        // Assert
        assertThat(path.campaignId()).isEqualTo(CampaignId.of("alarm"));
        assertThat(path.name()).isEqualTo("The Ashwood Alarm");
        assertThat(path.nodes()).extracting(
                CampaignPathNode::questId, CampaignPathNode::questName, CampaignPathNode::status)
                .containsExactly(
                        tuple(QuestId.of("defend"), "Defend Ashwood", QuestStatus.ACTIVE),
                        tuple(QuestId.of("timber"), "Timber", QuestStatus.COMPLETED),
                        tuple(QuestId.of("missing"), "missing", QuestStatus.LOCKED),
                        tuple(QuestId.of("nameless"), "nameless", QuestStatus.LOCKED));

        // Act
        statuses.put(player, QuestId.of("defend"), QuestStatus.COMPLETED);
        campaign.getQuests().clear();

        // Assert
        assertThat(path.nodes()).hasSize(4);
        assertThat(path.nodes().getFirst().status()).isEqualTo(QuestStatus.ACTIVE);
    }

    @Test
    void missingDefinitionStaysLockedEvenWithStalePlayerStatus() {
        // Arrange
        statuses.put(player, QuestId.of("missing"), QuestStatus.ACTIVE);

        // Act
        CampaignPath path = query.pathOf(player, CampaignId.of("alarm")).orElseThrow();

        // Assert
        assertThat(path.nodes().get(2).status()).isEqualTo(QuestStatus.LOCKED);
    }

    @Test
    void unknownCampaignHasNoPathAndMissingNameUsesId() {
        // Act & Assert
        assertThat(query.pathOf(player, CampaignId.of("unknown"))).isEmpty();

        // Arrange
        campaign.setName(null);

        // Act
        CampaignPath path = query.pathOf(player, CampaignId.of("alarm")).orElseThrow();

        // Assert
        assertThat(path.name()).isEqualTo("alarm");
    }

    private static Campaign campaign() {
        Campaign campaign = new Campaign();
        campaign.setId(CampaignId.of("alarm"));
        campaign.setName("The Ashwood Alarm");
        campaign.setQuests(new ArrayList<>(List.of(QuestId.of("defend"), QuestId.of("timber"), QuestId.of("missing"), QuestId.of("nameless"))));
        return campaign;
    }
}
