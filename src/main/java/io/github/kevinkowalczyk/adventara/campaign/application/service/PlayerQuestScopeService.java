package io.github.kevinkowalczyk.adventara.campaign.application.service;

import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.PlayerQuestScopeQuery;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.PlayerCampaignStateReader;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Availability;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Campaign-backed implementation of the player-facing quest scopes. */
@Service
@RequiredArgsConstructor
public class PlayerQuestScopeService implements PlayerQuestScopeQuery {

    private final QuestStatusQuery statusQuery;
    private final PlayerCampaignStateReader campaignState;
    private final CampaignRepository campaignRepository;
    private final QuestCatalogQuery questCatalog;

    @Override
    public Set<String> getCurrentQuestNames(UUID playerId) {
        Set<String> questNames = new LinkedHashSet<>(getStandaloneQuestNames());
        questNames.addAll(getTrackedCampaignQuestNames(playerId));
        return Set.copyOf(questNames);
    }

    @Override
    public Set<String> getTrackedCampaignQuestNames(UUID playerId) {
        return campaignState.getTrackedCampaign(playerId)
                .map(campaignRepository::getQuestKeys)
                .map(Set::copyOf)
                .orElseGet(Set::of);
    }

    @Override
    public Set<String> getAllActiveQuestNames(UUID playerId) {
        Set<String> questNames = new LinkedHashSet<>(getStandaloneQuestNames());
        campaignState.getCampaignIdsWithStatus(playerId, CampaignStatus.IN_PROGRESS).stream()
                .map(campaignRepository::getQuestKeys)
                .forEach(questNames::addAll);
        return Set.copyOf(questNames);
    }

    @Override
    public Set<String> getStandaloneQuestNames() {
        return campaignRepository.getStandaloneQuestNames();
    }

    @Override
    public Set<String> getDialogueQuestNames(UUID playerId) {
        Set<String> startedQuests = new LinkedHashSet<>(
                statusQuery.keysWithStatus(playerId, QuestStatus.ACTIVE));
        startedQuests.addAll(statusQuery.keysWithStatus(playerId, QuestStatus.READY));
        startedQuests.addAll(statusQuery.keysWithStatus(playerId, QuestStatus.COMPLETED));

        return startedQuests.stream()
                .flatMap(questKey -> questCatalog.getQuest(questKey).stream())
                .filter(quest -> quest.method() == Availability.DIALOGUE)
                .map(Quest::id)
                .collect(Collectors.toUnmodifiableSet());
    }
}
