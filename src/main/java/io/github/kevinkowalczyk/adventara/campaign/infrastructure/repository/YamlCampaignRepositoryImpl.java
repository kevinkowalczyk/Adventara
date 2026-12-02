package io.github.kevinkowalczyk.adventara.campaign.infrastructure.repository;

import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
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
    private final Map<String, Campaign> campaignsById;
    private final Map<String, List<String>> questNamesByCampaignId;
    private final Map<String, String> campaignIdByQuestName;
    private final Set<String> standaloneQuestNames;

    public YamlCampaignRepositoryImpl(
            CampaignLoader campaignLoader,
            QuestCatalogQuery questCatalog,
            @Qualifier("campaignResourceNames") List<String> resourceNames
    ) {
        List<Campaign> campaigns = loadCampaigns(campaignLoader, resourceNames);
        Map<String, Campaign> campaignsById = new LinkedHashMap<>();
        Map<String, List<String>> questNamesByCampaignId = new LinkedHashMap<>();
        Map<String, String> campaignIdByQuestKey = new LinkedHashMap<>();

        for (Campaign campaign : campaigns) {
            String campaignId = requireText(campaign.getId(), "Campaign id");
            if (campaignsById.putIfAbsent(campaignId, campaign) != null) {
                throw new CampaignException("Duplicate campaign id: " + campaignId);
            }

            List<String> questNames = campaign.getQuests() == null
                    ? List.of()
                    : List.copyOf(campaign.getQuests());
            questNamesByCampaignId.put(campaignId, questNames);

            for (String questName : questNames) {
                requireText(questName, "Quest name in campaign " + campaignId);
                String previousCampaignId = campaignIdByQuestKey.putIfAbsent(questName, campaignId);
                if (previousCampaignId != null) {
                    throw new CampaignException(
                            "Quest '%s' belongs to multiple campaigns: %s and %s"
                                    .formatted(questName, previousCampaignId, campaignId)
                    );
                }
            }
        }

        Set<String> standaloneQuestNames = new LinkedHashSet<>(questCatalog.playableQuests().keySet());
        standaloneQuestNames.removeAll(campaignIdByQuestKey.keySet());

        this.campaignsById = Map.copyOf(campaignsById);
        this.campaigns = List.copyOf(campaigns);
        this.questNamesByCampaignId = Map.copyOf(questNamesByCampaignId);
        this.campaignIdByQuestName = Map.copyOf(campaignIdByQuestKey);
        this.standaloneQuestNames = Set.copyOf(standaloneQuestNames);
    }

    @Override
    public List<Campaign> findAll() {
        return campaigns;
    }

    @Override
    public Optional<Campaign> findById(String campaignId) {
        return Optional.ofNullable(campaignsById.get(campaignId));
    }

    @Override
    public List<String> getQuestKeys(String campaignId) {
        return questNamesByCampaignId.getOrDefault(campaignId, List.of());
    }

    @Override
    public Optional<String> findCampaignIdForQuest(String questKey) {
        return Optional.ofNullable(campaignIdByQuestName.get(questKey));
    }

    @Override
    public Set<String> getStandaloneQuestNames() {
        return standaloneQuestNames;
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

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new CampaignException(fieldName + " must not be blank");
        }
        return value;
    }
}
