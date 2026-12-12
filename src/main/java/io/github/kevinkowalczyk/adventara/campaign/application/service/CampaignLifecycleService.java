package io.github.kevinkowalczyk.adventara.campaign.application.service;

import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignCompletionUseCase;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignInteractionUseCase;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignUnlockUseCase;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignUntrackingUseCase;
import io.github.kevinkowalczyk.adventara.campaign.application.port.outbound.CampaignLogRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.domain.log.CampaignLog;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestUnlockUseCase;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Coordinates campaign transitions. The {@link CampaignLog} decides which transitions apply and records
 * their events; this service looks up the definitions it needs, saves the log and publishes the events
 * in the order the log recorded them. A campaign can start only from {@code AVAILABLE}; multiple campaigns
 * may be in progress while exactly one is tracked for presentation. Completion is accepted only from
 * {@code IN_PROGRESS}.
 */
@Service
@RequiredArgsConstructor
public class CampaignLifecycleService implements CampaignInteractionUseCase, CampaignCompletionUseCase,
        CampaignUnlockUseCase, CampaignUntrackingUseCase {

    private final CampaignLogRepository logs;
    private final CampaignRepository campaignRepository;
    private final QuestUnlockUseCase questUnlocks;
    private final DomainEventPublisher eventPublisher;

    /**
     * An available campaign is activated, and its quests that are eligible are unlocked right after the
     * activation event. An in-progress campaign is selected for tracking.
     */
    @Override
    public void interact(UUID playerId, CampaignId campaignId) {
        logs.find(playerId).ifPresent(log -> {
            if (log.activate(campaignId)) {
                commit(log);
                questUnlocks.unlockEligible(playerId, campaignRepository.getQuestIds(campaignId));
            } else if (log.track(campaignId)) {
                commit(log);
            }
        });
    }

    @Override
    public void untrack(UUID playerId, CampaignId campaignId) {
        logs.find(playerId).ifPresent(log -> {
            if (log.untrack(campaignId)) {
                commit(log);
            }
        });
    }

    @Override
    public void completeCampaignForFinalQuest(UUID playerId, QuestId questId) {
        campaignRepository.findCampaignIdForQuest(questId)
                .flatMap(campaignRepository::findById)
                .filter(campaign -> campaign.getCompletion() != null)
                .filter(campaign -> questId.equals(campaign.getCompletion().getFinalQuest()))
                .ifPresent(campaign -> completeCampaign(playerId, campaign.getId()));
    }

    /** IN_PROGRESS -> COMPLETED; the log clears the tracking, then the event is published, then dependents unlock. */
    private void completeCampaign(UUID playerId, CampaignId campaignId) {
        logs.find(playerId).ifPresent(log -> {
            if (log.complete(campaignId)) {
                commit(log);
                unlockEligibleCampaigns(playerId);
            }
        });
    }

    /**
     * Unlocks the locked campaigns whose requirements are met. All requirements are evaluated before anything
     * changes, so a failing evaluation changes nothing and propagates. Then each eligible campaign is unlocked
     * and its event is published before the next one changes, in campaign identifier order. A campaign
     * unlocked by this pass does not make another one eligible in the same pass.
     */
    @Override
    public void unlockEligibleCampaigns(UUID playerId) {
        logs.find(playerId).ifPresent(log -> {
            List<Campaign> lockedCampaigns = log.campaignsWithStatus(CampaignStatus.LOCKED).stream()
                    .map(campaignRepository::findById)
                    .flatMap(Optional::stream)
                    .toList();
            for (CampaignId campaignId : log.eligibleForUnlock(lockedCampaigns)) {
                if (log.unlock(campaignId)) {
                    commit(log);
                }
            }
        });
    }

    /** Marks the player dirty, then publishes the events the log recorded, in order. */
    private void commit(CampaignLog log) {
        logs.changed(log);
        log.pullEvents().forEach(eventPublisher::publish);
    }
}
