package io.github.kevinkowalczyk.adventara.campaign.application.service;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignPath;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignPathNode;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignPathQuery;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Builds a player's campaign path from configured quest order and cached quest status. */
@Service
public class CampaignPathQueryService implements CampaignPathQuery {

    private final CampaignRepository campaigns;
    private final QuestCatalogQuery quests;
    private final QuestStatusQuery questStatuses;

    public CampaignPathQueryService(
            CampaignRepository campaigns,
            QuestCatalogQuery quests,
            QuestStatusQuery questStatuses
    ) {
        this.campaigns = Objects.requireNonNull(campaigns, "campaigns");
        this.quests = Objects.requireNonNull(quests, "quests");
        this.questStatuses = Objects.requireNonNull(questStatuses, "questStatuses");
    }

    @Override
    public Optional<CampaignPath> pathOf(UUID player, CampaignId campaignId) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(campaignId, "campaignId");
        return campaigns.findById(campaignId).map(campaign -> toPath(player, campaign));
    }

    private CampaignPath toPath(UUID player, Campaign campaign) {
        List<QuestId> questIds = campaign.getQuests() == null
                ? List.of() : List.copyOf(campaign.getQuests());
        Map<QuestId, QuestStatus> statuses = questStatuses.allFor(player).statuses();
        List<CampaignPathNode> nodes = questIds.stream()
                .map(questId -> node(questId, statuses))
                .toList();
        String name = displayName(campaign);
        return new CampaignPath(campaign.getId(), name, name, nodes);
    }

    private CampaignPathNode node(QuestId questId, Map<QuestId, QuestStatus> statuses) {
        Optional<Quest> definition = quests.getQuest(questId)
                .filter(quest -> questId.equals(quest.id()));
        String questName = definition.map(quest -> nonBlank(quest.name(), questId.value())).orElse(questId.value());
        QuestStatus status = definition.isPresent()
                ? statuses.getOrDefault(questId, QuestStatus.LOCKED)
                : QuestStatus.LOCKED;
        return new CampaignPathNode(
                questId, questName, status);
    }

    private static String displayName(Campaign campaign) {
        return nonBlank(campaign.getName(), campaign.getId().value());
    }

    private static String nonBlank(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
