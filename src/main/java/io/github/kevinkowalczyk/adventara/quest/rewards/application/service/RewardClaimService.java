package io.github.kevinkowalczyk.adventara.quest.rewards.application.service;

import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestLogRepository;
import io.github.kevinkowalczyk.adventara.quest.domain.events.reward.RewardDeliveryFinishedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.log.QuestLog;
import io.github.kevinkowalczyk.adventara.quest.domain.log.RewardClaim;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardDeliveryResult;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardGrantEntry;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.inbound.RewardClaimUseCase;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.inbound.RewardGrantUseCase;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.outbound.RewardDeliveryDispatcher;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Hands out the reward claims of a player's {@link QuestLog} and records each outcome there. Claims are
 * stored as being in delivery before anything is handed out, so a delivery cut off by a crash is found as
 * uncertain when the log is loaded again, and is not repeated.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RewardClaimService implements RewardClaimUseCase {

    private final QuestLogRepository questLogs;
    private final RewardGrantUseCase rewards;
    private final RewardDeliveryDispatcher dispatcher;
    private final DomainEventPublisher eventPublisher;

    @Override
    public void deliverOpenClaims(UUID player) {
        questLogs.find(player).ifPresent(questLog -> {
            List<RewardClaim> claims = questLog.rewardClaims().stream()
                    .filter(claim -> questLog.beginDelivery(claim.id()))
                    .toList();
            if (claims.isEmpty()) {
                return;
            }
            questLogs.changed(questLog);
            dispatcher.saveThenDeliver(player, () -> deliver(questLog, claims), () -> abort(questLog, claims));
        });
    }

    private void deliver(QuestLog questLog, List<RewardClaim> claims) {
        List<RewardClaim> handedOut = new ArrayList<>();
        for (RewardClaim claim : claims) {
            // Refused for a claim that the end of the session reopened meanwhile.
            if (questLog.beginHandOut(claim.id())) {
                handOut(questLog, claim);
                questLogs.changed(questLog);
                handedOut.add(claim);
            }
        }
        publishFinished(questLog, handedOut);
    }

    /** Nothing was handed out, because the claims could not be stored or the player is gone. */
    private void abort(QuestLog questLog, List<RewardClaim> claims) {
        List<RewardClaim> reopened = claims.stream()
                .filter(claim -> questLog.reopen(claim.id()))
                .toList();
        if (reopened.isEmpty()) {
            return;
        }
        questLogs.changed(questLog);
        log.warn("Rewards of player {} were not delivered, because the player could not be saved or has left; "
                + "they are attempted again at the next login", questLog.player());
        publishFinished(questLog, reopened);
    }

    private void publishFinished(QuestLog questLog, List<RewardClaim> claims) {
        Set<QuestId> outstanding = questLog.rewardClaims().stream()
                .map(RewardClaim::questId)
                .collect(Collectors.toSet());
        claims.stream()
                .map(RewardClaim::questId)
                .distinct()
                .forEach(questId -> eventPublisher.publish(new RewardDeliveryFinishedEvent(
                        questLog.player(), questId, !outstanding.contains(questId))));
    }

    private void handOut(QuestLog questLog, RewardClaim claim) {
        RewardGrantEntry entry;
        try {
            entry = rewards.grantRewards(questLog.player(), List.of(claim.reward())).entries().getFirst();
        } catch (RuntimeException failure) {
            questLog.markUncertain(claim.id());
            log.error("Reward delivery threw for player {}, quest {}, claim {} ({} x{}); the player may "
                            + "already have it, so it is not repeated",
                    questLog.player(), claim.questId(), claim.id(), claim.reward().name(),
                    claim.reward().amount(), failure);
            return;
        }
        settle(questLog, claim, entry);
    }

    /** The gold-nugget fallback replaces the money, so its outcome decides when it was attempted. */
    private void settle(QuestLog questLog, RewardClaim claim, RewardGrantEntry entry) {
        RewardDeliveryResult result = entry.fallback().orElse(entry.result());
        switch (result.status()) {
            case SUCCESS -> {
                questLog.delivered(claim.id());
                if (entry.fallback().isPresent()) {
                    log.warn("Player {} received gold nuggets instead of money for quest {} (x{}): {}",
                            questLog.player(), claim.questId(), claim.reward().amount(), entry.result().detail());
                }
            }
            case PLAYER_UNAVAILABLE, ECONOMY_UNAVAILABLE, REJECTED -> {
                questLog.reopen(claim.id());
                log.warn("Reward not delivered to player {}, quest {}, claim {} ({} x{}): {} ({}); "
                                + "it is attempted again at the next login",
                        questLog.player(), claim.questId(), claim.id(), claim.reward().name(),
                        claim.reward().amount(), result.status(), result.detail());
            }
            case UNCERTAIN -> {
                questLog.markUncertain(claim.id());
                log.error("Reward delivery unclear for player {}, quest {}, claim {} ({} x{}): {} ({}); "
                                + "the player may already have it, so it is not repeated",
                        questLog.player(), claim.questId(), claim.id(), claim.reward().name(),
                        claim.reward().amount(), result.status(), result.detail());
            }
        }
    }
}
