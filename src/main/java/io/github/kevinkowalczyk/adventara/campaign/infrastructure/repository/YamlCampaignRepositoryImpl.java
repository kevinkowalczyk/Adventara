package io.github.kevinkowalczyk.adventara.campaign.infrastructure.repository;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.exceptions.CampaignException;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.config.CampaignConfig;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.loader.CampaignLoader;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.mapper.CampaignMapper;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.validator.CampaignValidationResult;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.validator.CampaignValidator;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Builds an immutable campaign catalogue from YAML definitions and creates
 * lookup indexes for campaign ids, quest ownership and standalone quests.
 */
@Repository
public class YamlCampaignRepositoryImpl implements CampaignRepository {

    private final List<Campaign> campaigns;
    private final Map<CampaignId, Campaign> campaignsById;
    private final Map<QuestId, CampaignId> campaignIdByQuestId;
    private final Set<QuestId> standaloneQuestIds;

    /**
     * @throws CampaignException if a definition file cannot be read or any definition is invalid; the message
     *         contains every validation error
     */
    public YamlCampaignRepositoryImpl(
            CampaignLoader campaignLoader,
            CampaignValidator validator,
            CampaignMapper mapper,
            QuestCatalogQuery questCatalog,
            @Qualifier("campaignResourceNames") List<String> resourceNames
    ) {
        campaigns = loadValidatedCampaigns(campaignLoader, validator, mapper, questCatalog, resourceNames);

        Map<CampaignId, Campaign> byId = new HashMap<>();
        Map<QuestId, CampaignId> byQuest = new HashMap<>();
        for (Campaign campaign : campaigns) {
            byId.put(campaign.id(), campaign);
            campaign.quests().forEach(questId -> byQuest.put(questId, campaign.id()));
        }
        campaignsById = Map.copyOf(byId);
        campaignIdByQuestId = Map.copyOf(byQuest);
        standaloneQuestIds = questCatalog.playableQuests().keySet().stream()
                .filter(questId -> !campaignIdByQuestId.containsKey(questId))
                .collect(Collectors.toUnmodifiableSet());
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
        return findById(campaignId).map(Campaign::quests).orElseGet(List::of);
    }

    @Override
    public Optional<CampaignId> findCampaignIdForQuest(QuestId questId) {
        return Optional.ofNullable(campaignIdByQuestId.get(questId));
    }

    @Override
    public Collection<QuestId> getStandaloneQuestIds() {
        return standaloneQuestIds;
    }

    private static List<Campaign> loadValidatedCampaigns(
            CampaignLoader campaignLoader,
            CampaignValidator validator,
            CampaignMapper mapper,
            QuestCatalogQuery questCatalog,
            List<String> resourceNames
    ) {
        try {
            List<CampaignConfig> configs = campaignLoader.loadAll(resourceNames);
            List<CampaignValidationResult> errors =
                    validator.validateAll(configs, questCatalog.allQuests().keySet());
            if (!errors.isEmpty()) {
                throw new CampaignException("Campaign validation failed:" + System.lineSeparator()
                        + errors.stream().map(Object::toString).collect(Collectors.joining(System.lineSeparator())));
            }
            return configs.stream().map(mapper::map).toList();
        } catch (IOException exception) {
            throw new CampaignException("Campaigns couldn't be loaded", exception);
        }
    }
}
