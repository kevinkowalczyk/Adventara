package de.htwsaar.stl.questplugin.campaign.domain;

import de.htwsaar.stl.questplugin.campaign.domain.exceptions.CampaignException;
import de.htwsaar.stl.questplugin.campaign.domain.loader.CampaignLoader;
import de.htwsaar.stl.questplugin.campaign.domain.model.Campaign;
import de.htwsaar.stl.questplugin.quest.service.QuestService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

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
            QuestService questService,
            @Qualifier("campaignResourceNames") List<String> resourceNames
    ) {
        List<Campaign> campaigns = loadCampaigns(campaignLoader, resourceNames);
        Map<String, Campaign> campaignsById = new LinkedHashMap<>();
        Map<String, List<String>> questNamesByCampaignId = new LinkedHashMap<>();
        Map<String, String> campaignIdByQuestName = new LinkedHashMap<>();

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
                String previousCampaignId = campaignIdByQuestName.putIfAbsent(questName, campaignId);
                if (previousCampaignId != null) {
                    throw new CampaignException(
                            "Quest '%s' belongs to multiple campaigns: %s and %s"
                                    .formatted(questName, previousCampaignId, campaignId)
                    );
                }
            }
        }

        Set<String> standaloneQuestNames = new LinkedHashSet<>(questService.getAllQuests().keySet());
        standaloneQuestNames.removeAll(campaignIdByQuestName.keySet());

        this.campaignsById = Map.copyOf(campaignsById);
        this.campaigns = List.copyOf(campaigns);
        this.questNamesByCampaignId = Map.copyOf(questNamesByCampaignId);
        this.campaignIdByQuestName = Map.copyOf(campaignIdByQuestName);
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
    public List<String> getQuestNames(String campaignId) {
        return questNamesByCampaignId.getOrDefault(campaignId, List.of());
    }

    @Override
    public Optional<String> findCampaignIdForQuest(String questName) {
        return Optional.ofNullable(campaignIdByQuestName.get(questName));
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
