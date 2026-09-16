package de.htwsaar.stl.questplugin.testsupport;

import de.htwsaar.stl.questplugin.campaign.domain.CampaignRepository;
import de.htwsaar.stl.questplugin.campaign.domain.model.Campaign;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class InMemoryCampaignRepository implements CampaignRepository {

    private final Map<String, Campaign> campaigns;
    private final Map<String, String> campaignByQuest;
    private final Set<String> standaloneQuests;

    public InMemoryCampaignRepository(
            Collection<Campaign> campaigns,
            Set<String> standaloneQuests
    ) {
        this.campaigns = campaigns.stream()
                .collect(Collectors.toUnmodifiableMap(
                        Campaign::getId,
                        Function.identity()
                ));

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
    public Optional<Campaign> findById(String campaignId) {
        return Optional.ofNullable(campaigns.get(campaignId));
    }

    @Override
    public List<String> getQuestNames(String campaignId) {
        return findById(campaignId)
                .map(Campaign::getQuests)
                .orElseGet(List::of);
    }

    @Override
    public Optional<String> findCampaignIdForQuest(String questName) {
        return Optional.ofNullable(campaignByQuest.get(questName));
    }

    @Override
    public Set<String> getStandaloneQuestNames() {
        return standaloneQuests;
    }
}