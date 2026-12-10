package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class InMemoryCampaignRepository implements CampaignRepository {

    private final Map<CampaignId, Campaign> campaigns;
    private final Map<QuestId, CampaignId> campaignByQuest;
    private final Set<QuestId> standaloneQuests;

    public InMemoryCampaignRepository(
            Collection<Campaign> campaigns,
            Set<QuestId> standaloneQuests
    ) {
        // Keeps the configured order like the YAML repository.
        this.campaigns = Collections.unmodifiableMap(campaigns.stream()
                .collect(Collectors.toMap(
                        Campaign::getId,
                        Function.identity(),
                        (first, second) -> first,
                        LinkedHashMap::new
                )));

        this.campaignByQuest = campaigns.stream()
                .flatMap(campaign -> campaign.getQuests().stream()
                        .map(quest -> Map.entry(quest, campaign.getId())))
                .collect(Collectors.toUnmodifiableMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue
                ));

        this.standaloneQuests = Set.copyOf(standaloneQuests);
    }

    @Override
    public List<Campaign> findAll() {
        return List.copyOf(campaigns.values());
    }

    @Override
    public Optional<Campaign> findById(CampaignId campaignId) {
        return Optional.ofNullable(campaigns.get(campaignId));
    }

    @Override
    public List<QuestId> getQuestIds(CampaignId campaignId) {
        return findById(campaignId)
                .map(Campaign::getQuests)
                .orElseGet(List::of);
    }

    @Override
    public Optional<CampaignId> findCampaignIdForQuest(QuestId questName) {
        return Optional.ofNullable(campaignByQuest.get(questName));
    }

    @Override
    public Collection<QuestId> getStandaloneQuestIds() {
        return standaloneQuests;
    }
}