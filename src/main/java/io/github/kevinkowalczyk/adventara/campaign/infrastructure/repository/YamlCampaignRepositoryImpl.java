package io.github.kevinkowalczyk.adventara.campaign.infrastructure.repository;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.exceptions.CampaignException;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.loader.CampaignLoader;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.util.*;

/**
 * Builds an immutable campaign catalogue from YAML definitions and creates
 * lookup indexes for campaign ids, quest ownership and standalone quests.
 */
@Repository
public class YamlCampaignRepositoryImpl implements CampaignRepository {

    private final List<Campaign> campaigns;
    private final Map<CampaignId, Campaign> campaignsById;
    private final Map<CampaignId, List<QuestId>> questIdsByCampaignId;
    private final Map<QuestId, CampaignId> campaignIdByQuestId;
    private final Set<QuestId> standaloneQuestIds;

    public YamlCampaignRepositoryImpl(
            CampaignLoader campaignLoader,
            QuestCatalogQuery questCatalog,
            @Qualifier("campaignResourceNames") List<String> resourceNames
    ) {
        List<Campaign> campaigns = loadCampaigns(campaignLoader, resourceNames);
        Map<CampaignId, Campaign> campaignsById = new LinkedHashMap<>();
        Map<CampaignId, List<QuestId>> questIdsByCampaignId = new LinkedHashMap<>();
        Map<QuestId, CampaignId> campaignIdByQuestId = new LinkedHashMap<>();

        for (Campaign campaign : campaigns) {
            CampaignId campaignId = requireCampaignId(campaign.getId());
            if (campaignsById.putIfAbsent(campaignId, campaign) != null) {
                throw new CampaignException("Duplicate campaign id: " + campaignId);
            }

            List<QuestId> configuredQuests = campaign.getQuests() == null ? List.of() : campaign.getQuests();
            if (configuredQuests.stream().anyMatch(Objects::isNull)) {
                throw new CampaignException("Quest name in campaign " + campaignId + " must not be blank");
            }
            List<QuestId> questIds = List.copyOf(configuredQuests);
            questIdsByCampaignId.put(campaignId, questIds);

            for (QuestId questId : questIds) {
                CampaignId previousCampaignId = campaignIdByQuestId.putIfAbsent(questId, campaignId);
                if (previousCampaignId != null) {
                    throw new CampaignException(
                            "Quest '%s' belongs to multiple campaigns: %s and %s"
                                    .formatted(questId, previousCampaignId, campaignId)
                    );
                }
            }
        }

        Set<QuestId> standaloneQuestIds = new LinkedHashSet<>(questCatalog.playableQuests().keySet());
        standaloneQuestIds.removeAll(campaignIdByQuestId.keySet());

        this.campaignsById = Map.copyOf(campaignsById);
        this.campaigns = List.copyOf(campaigns);
        this.questIdsByCampaignId = Map.copyOf(questIdsByCampaignId);
        this.campaignIdByQuestId = Map.copyOf(campaignIdByQuestId);
        this.standaloneQuestIds = Set.copyOf(standaloneQuestIds);
    }

    @Override
    public List<Campaign> findAll() {
        return campaigns;
    }

    @Override
    public Optional<Campaign> findById(CampaignId campaignId) {
        return Optional.ofNullable(campaignsById.get(campaignId));
    }

    @Override
    public List<QuestId> getQuestIds(CampaignId campaignId) {
        return questIdsByCampaignId.getOrDefault(campaignId, List.of());
    }

    @Override
    public Optional<CampaignId> findCampaignIdForQuest(QuestId questId) {
        return Optional.ofNullable(campaignIdByQuestId.get(questId));
    }

    @Override
    public Collection<QuestId> getStandaloneQuestIds() {
        return standaloneQuestIds;
    }

    private static List<Campaign> loadCampaigns(
            CampaignLoader campaignLoader,
            List<String> resourceNames
    ) {
        try {
            return campaignLoader.loadAll(resourceNames);
        } catch (IOException exception) {
            throw new CampaignException("Campaigns couldn't be loaded", exception);
        }
    }

    private static CampaignId requireCampaignId(CampaignId value) {
        if (value == null) {
            throw new CampaignException("Campaign id must not be blank");
        }
        return value;
    }
}
