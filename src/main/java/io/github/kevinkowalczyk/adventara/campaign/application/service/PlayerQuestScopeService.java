package io.github.kevinkowalczyk.adventara.campaign.application.service;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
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

import java.util.Collection;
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
    public Collection<QuestId> getCurrentQuestIds(UUID playerId) {
        Set<QuestId> questIds = new LinkedHashSet<>(getStandaloneQuestIds());
        questIds.addAll(getTrackedCampaignQuestIds(playerId));
        return Set.copyOf(questIds);
    }

    @Override
    public Collection<QuestId> getTrackedCampaignQuestIds(UUID playerId) {
        return campaignState.getTrackedCampaignId(playerId)
                .map(campaignRepository::getQuestIds)
                .map(Set::copyOf)
                .orElseGet(Set::of);
    }

    @Override
    public Collection<QuestId> getAllActiveQuestIds(UUID playerId) {
        Set<QuestId> questIds = new LinkedHashSet<>(getStandaloneQuestIds());
        campaignState.getCampaignIdsWithStatus(playerId, CampaignStatus.IN_PROGRESS).stream()
                .map(campaignRepository::getQuestIds)
                .forEach(questIds::addAll);
        return Set.copyOf(questIds);
    }

    @Override
    public Collection<QuestId> getStandaloneQuestIds() {
        return campaignRepository.getStandaloneQuestIds();
    }

    @Override
    public Collection<QuestId> getDialogueQuestIds(UUID playerId) {
        Set<QuestId> startedQuests = new LinkedHashSet<>(
                statusQuery.keysWithStatus(playerId, QuestStatus.ACTIVE));
        startedQuests.addAll(statusQuery.keysWithStatus(playerId, QuestStatus.READY));
        startedQuests.addAll(statusQuery.keysWithStatus(playerId, QuestStatus.COMPLETED));

        return startedQuests.stream()
                .flatMap(questId -> questCatalog.getQuest(questId).stream())
                .filter(quest -> quest.method() == Availability.DIALOGUE)
                .map(Quest::id)
                .collect(Collectors.toUnmodifiableSet());
    }
}
